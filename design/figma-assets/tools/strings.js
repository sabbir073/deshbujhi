// Adds or replaces Android string resources in a Bangla and an English file at once.
// Usage: node strings.js <module res dir> <json file>
// The JSON file is { "key": ["বাংলা", "English"], ... }; a null value removes the key.
const fs = require('fs');
const path = require('path');

const [resDir, jsonFile] = process.argv.slice(2);
const entries = JSON.parse(fs.readFileSync(jsonFile, 'utf8'));

const escape = (text) => text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/'/g, "\\'");

function apply(file, column) {
  let xml = fs.existsSync(file)
    ? fs.readFileSync(file, 'utf8')
    : '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n';
  for (const [key, value] of Object.entries(entries)) {
    const existing = new RegExp(`\\n?[ \\t]*<string name="${key}">[\\s\\S]*?</string>`);
    xml = xml.replace(existing, '');
    if (value === null) continue;
    xml = xml.replace('</resources>', `    <string name="${key}">${escape(value[column])}</string>\n</resources>`);
  }
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, xml);
}

apply(path.join(resDir, 'values', 'strings.xml'), 0);
apply(path.join(resDir, 'values-en', 'strings.xml'), 1);
