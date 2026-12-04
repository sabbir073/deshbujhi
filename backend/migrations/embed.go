// Package migrations holds the SQL schema migrations, embedded into the API binary.
package migrations

import "embed"

//go:embed *.sql
var FS embed.FS
