// Package sheet reads the rows of a spreadsheet file, either CSV or XLSX.
// Every cell comes back as text, and a row keeps the number it has in the file.
package sheet

import (
	"archive/zip"
	"bytes"
	"encoding/csv"
	"encoding/xml"
	"errors"
	"io"
	"path"
	"strconv"
	"strings"
	"unicode/utf8"
)

var (
	// ErrUnknownFormat means the file name ends in neither .csv nor .xlsx.
	ErrUnknownFormat = errors.New("sheet: not a CSV or XLSX file")
	// ErrBroken means the file is damaged or is not what its name says.
	ErrBroken = errors.New("sheet: the file cannot be read")
	// ErrNotUTF8 means a CSV file was saved in an old encoding, which garbles Bangla.
	ErrNotUTF8 = errors.New("sheet: the CSV file is not UTF-8")
	// ErrTooLarge means the file holds more than a sheet of questions ever needs.
	ErrTooLarge = errors.New("sheet: the file is too large")
)

const (
	// A packed XLSX of a few hundred kilobytes can unpack to gigabytes. This is the most
	// one part of it may unpack to.
	maxUnpackedBytes = 16 << 20
	maxRows          = 5000
	maxColumns       = 64
)

// Read gives the rows of the first sheet of the file. Row i of the result is row i+1 of
// the spreadsheet, so empty rows are kept.
func Read(fileName string, data []byte) ([][]string, error) {
	switch strings.ToLower(path.Ext(fileName)) {
	case ".csv":
		return readCSV(data)
	case ".xlsx":
		return readXLSX(data)
	}
	return nil, ErrUnknownFormat
}

func readCSV(data []byte) ([][]string, error) {
	data = bytes.TrimPrefix(data, []byte{0xEF, 0xBB, 0xBF})
	if !utf8.Valid(data) {
		return nil, ErrNotUTF8
	}
	reader := csv.NewReader(bytes.NewReader(data))
	reader.FieldsPerRecord = -1
	reader.LazyQuotes = true

	var rows [][]string
	for {
		row, err := reader.Read()
		if errors.Is(err, io.EOF) {
			return rows, nil
		}
		if err != nil {
			return nil, ErrBroken
		}
		if len(rows) == maxRows {
			return nil, ErrTooLarge
		}
		if len(row) > maxColumns {
			row = row[:maxColumns]
		}
		rows = append(rows, row)
	}
}

// The parts of an XLSX file that are read. Text can sit in one <t> or in several runs.
type (
	xlsxText struct {
		Plain []string `xml:"t"`
		Runs  []string `xml:"r>t"`
	}
	xlsxStrings struct {
		Items []xlsxText `xml:"si"`
	}
	xlsxWorkbook struct {
		Sheets []struct {
			RelationID string `xml:"id,attr"`
		} `xml:"sheets>sheet"`
	}
	xlsxRelations struct {
		Items []struct {
			ID     string `xml:"Id,attr"`
			Target string `xml:"Target,attr"`
		} `xml:"Relationship"`
	}
	xlsxSheet struct {
		Rows []struct {
			Number int `xml:"r,attr"`
			Cells  []struct {
				Ref    string   `xml:"r,attr"`
				Type   string   `xml:"t,attr"`
				Value  string   `xml:"v"`
				Inline xlsxText `xml:"is"`
			} `xml:"c"`
		} `xml:"sheetData>row"`
	}
)

func (t xlsxText) String() string {
	return strings.Join(t.Plain, "") + strings.Join(t.Runs, "")
}

func readXLSX(data []byte) ([][]string, error) {
	archive, err := zip.NewReader(bytes.NewReader(data), int64(len(data)))
	if err != nil {
		return nil, ErrBroken
	}
	files := make(map[string]*zip.File, len(archive.File))
	for _, file := range archive.File {
		files[file.Name] = file
	}

	// Texts are stored once in a list, and the cells point into it.
	var shared xlsxStrings
	if file, ok := files["xl/sharedStrings.xml"]; ok {
		if err := unpack(file, &shared); err != nil {
			return nil, err
		}
	}
	sheetFile, ok := files[firstSheetName(files)]
	if !ok {
		return nil, ErrBroken
	}
	var sheet xlsxSheet
	if err := unpack(sheetFile, &sheet); err != nil {
		return nil, err
	}

	var rows [][]string
	for _, row := range sheet.Rows {
		// A file may leave empty rows out. They are put back so the numbers stay right.
		number := row.Number
		if number == 0 {
			number = len(rows) + 1
		}
		if number > maxRows {
			return nil, ErrTooLarge
		}
		if number <= len(rows) {
			return nil, ErrBroken
		}
		for len(rows) < number-1 {
			rows = append(rows, nil)
		}

		var cells []string
		for _, cell := range row.Cells {
			column := len(cells)
			if cell.Ref != "" {
				column = columnOf(cell.Ref)
			}
			if column < 0 || column >= maxColumns {
				continue
			}
			var text string
			switch cell.Type {
			case "s":
				index, err := strconv.Atoi(strings.TrimSpace(cell.Value))
				if err != nil || index < 0 || index >= len(shared.Items) {
					return nil, ErrBroken
				}
				text = shared.Items[index].String()
			case "inlineStr":
				text = cell.Inline.String()
			case "b":
				text = "FALSE"
				if strings.TrimSpace(cell.Value) == "1" {
					text = "TRUE"
				}
			default:
				text = cell.Value
			}
			for len(cells) <= column {
				cells = append(cells, "")
			}
			cells[column] = text
		}
		rows = append(rows, cells)
	}
	return rows, nil
}

// firstSheetName finds the file of the first sheet through the workbook's own list.
// A workbook that cannot be followed is given the name nearly every program uses.
func firstSheetName(files map[string]*zip.File) string {
	const usual = "xl/worksheets/sheet1.xml"
	var workbook xlsxWorkbook
	var relations xlsxRelations
	bookFile, hasBook := files["xl/workbook.xml"]
	relationsFile, hasRelations := files["xl/_rels/workbook.xml.rels"]
	if !hasBook || !hasRelations || unpack(bookFile, &workbook) != nil || unpack(relationsFile, &relations) != nil ||
		len(workbook.Sheets) == 0 {
		return usual
	}
	for _, relation := range relations.Items {
		if relation.ID == workbook.Sheets[0].RelationID {
			if strings.HasPrefix(relation.Target, "/") {
				return strings.TrimPrefix(relation.Target, "/")
			}
			return path.Join("xl", relation.Target)
		}
	}
	return usual
}

// unpack reads one part of the archive as XML into dst.
func unpack(file *zip.File, dst any) error {
	reader, err := file.Open()
	if err != nil {
		return ErrBroken
	}
	defer reader.Close()
	raw, err := io.ReadAll(io.LimitReader(reader, maxUnpackedBytes+1))
	if err != nil {
		return ErrBroken
	}
	if len(raw) > maxUnpackedBytes {
		return ErrTooLarge
	}
	if xml.Unmarshal(raw, dst) != nil {
		return ErrBroken
	}
	return nil
}

// columnOf turns a cell reference into its column, counted from 0: "A7" is 0, "AB3" is 27.
// It is -1 when the reference has no letters.
func columnOf(ref string) int {
	column := 0
	for _, letter := range ref {
		if letter >= 'a' && letter <= 'z' {
			letter -= 'a' - 'A'
		}
		if letter < 'A' || letter > 'Z' {
			break
		}
		column = column*26 + int(letter-'A') + 1
		if column > maxColumns*26 {
			return -1
		}
	}
	return column - 1
}
