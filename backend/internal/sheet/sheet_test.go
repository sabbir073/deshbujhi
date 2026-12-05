package sheet

import (
	"archive/zip"
	"bytes"
	"errors"
	"reflect"
	"testing"
)

// xlsx packs the given parts into an XLSX file.
func xlsx(t *testing.T, parts map[string]string) []byte {
	t.Helper()
	var packed bytes.Buffer
	archive := zip.NewWriter(&packed)
	for name, content := range parts {
		part, err := archive.Create(name)
		if err != nil {
			t.Fatal(err)
		}
		if _, err := part.Write([]byte(content)); err != nil {
			t.Fatal(err)
		}
	}
	if err := archive.Close(); err != nil {
		t.Fatal(err)
	}
	return packed.Bytes()
}

const (
	workbook = `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
 xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
 <sheets><sheet name="Questions" sheetId="4" r:id="rId7"/><sheet name="Notes" sheetId="1" r:id="rId1"/></sheets></workbook>`
	relations = `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
 <Relationship Id="rId1" Target="worksheets/sheet1.xml"/><Relationship Id="rId7" Target="worksheets/sheet2.xml"/></Relationships>`
	sharedStrings = `<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
 <si><t>level</t></si><si><t>question</t></si>
 <si><r><t>খতিয়ান </t></r><r><t>কী?</t></r><rPh><t>ignored</t></rPh></si></sst>`
	questionsSheet = `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
 <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c></row>
 <row r="3"><c r="A3"><v>21</v></c><c r="B3" t="s"><v>2</v></c><c r="D3" t="inlineStr"><is><t>ভূমি অফিস</t></is></c><c r="E3" t="b"><v>1</v></c></row>
 </sheetData></worksheet>`
)

func TestReadXLSX(t *testing.T) {
	file := xlsx(t, map[string]string{
		"xl/workbook.xml":            workbook,
		"xl/_rels/workbook.xml.rels": relations,
		"xl/sharedStrings.xml":       sharedStrings,
		"xl/worksheets/sheet1.xml":   `<worksheet><sheetData><row r="1"><c r="A1"><v>wrong sheet</v></c></row></sheetData></worksheet>`,
		"xl/worksheets/sheet2.xml":   questionsSheet,
	})
	rows, err := Read("Batch.XLSX", file)
	if err != nil {
		t.Fatal(err)
	}
	want := [][]string{{"level", "question"}, nil, {"21", "খতিয়ান কী?", "", "ভূমি অফিস", "TRUE"}}
	if !reflect.DeepEqual(rows, want) {
		t.Fatalf("rows = %q, want %q", rows, want)
	}
}

func TestReadXLSXRefusesBrokenFiles(t *testing.T) {
	outOfRange := xlsx(t, map[string]string{
		"xl/worksheets/sheet1.xml": `<worksheet><sheetData><row r="1"><c r="A1" t="s"><v>5</v></c></row></sheetData></worksheet>`,
	})
	tooManyRows := xlsx(t, map[string]string{
		"xl/worksheets/sheet1.xml": `<worksheet><sheetData><row r="900000"><c r="A900000"><v>1</v></c></row></sheetData></worksheet>`,
	})
	cases := []struct {
		name string
		data []byte
		want error
	}{
		{"not a zip", []byte("level,question"), ErrBroken},
		{"no sheet", xlsx(t, map[string]string{"readme.txt": "hello"}), ErrBroken},
		{"a text that is not in the list", outOfRange, ErrBroken},
		{"a row far down the sheet", tooManyRows, ErrTooLarge},
	}
	for _, c := range cases {
		if _, err := Read("file.xlsx", c.data); !errors.Is(err, c.want) {
			t.Errorf("%s: err = %v, want %v", c.name, err, c.want)
		}
	}
}

func TestReadCSV(t *testing.T) {
	file := "\xEF\xBB\xBFlevel,question\n21,\"খতিয়ান কী,\nবলুন\"\n\n22,short row\n"
	rows, err := Read("batch.csv", []byte(file))
	if err != nil {
		t.Fatal(err)
	}
	// The CSV reader of Go leaves empty lines out, as spreadsheet programs write none.
	want := [][]string{{"level", "question"}, {"21", "খতিয়ান কী,\nবলুন"}, {"22", "short row"}}
	if !reflect.DeepEqual(rows, want) {
		t.Fatalf("rows = %q, want %q", rows, want)
	}

	if _, err := Read("batch.csv", []byte{'a', ',', 0xE0, 0xA6}); !errors.Is(err, ErrNotUTF8) {
		t.Errorf("old encoding: err = %v, want ErrNotUTF8", err)
	}
	if _, err := Read("batch.pdf", []byte("x")); !errors.Is(err, ErrUnknownFormat) {
		t.Errorf("pdf: err = %v, want ErrUnknownFormat", err)
	}
}

func TestColumnOf(t *testing.T) {
	for ref, want := range map[string]int{"A7": 0, "d3": 3, "Z1": 25, "AB3": 27, "7": -1, "": -1} {
		if got := columnOf(ref); got != want {
			t.Errorf("columnOf(%q) = %d, want %d", ref, got, want)
		}
	}
}
