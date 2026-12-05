/** Hands a text to the browser as a file to save. */
export function downloadText(fileName: string, mimeType: string, text: string): void {
  const url = URL.createObjectURL(new Blob([text], { type: mimeType }));
  const link = document.createElement("a");
  link.href = url;
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(url);
}

/** One cell of a CSV file. Text that a spreadsheet could read as a formula is defused. */
function csvCell(value: string | number | null): string {
  if (value === null) return "";
  let text = String(value);
  if (typeof value === "string" && /^[=+\-@\t\r]/.test(text)) text = `'${text}`;
  return /[",\r\n]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text;
}

/** The byte order mark. With it Excel reads the file as UTF-8. */
const BOM = String.fromCharCode(0xfeff);

/** Rows as CSV text, with a byte order mark so that Excel reads Bangla correctly. */
export function toCsv(rows: (string | number | null)[][]): string {
  return BOM + rows.map((row) => row.map(csvCell).join(",")).join("\r\n") + "\r\n";
}
