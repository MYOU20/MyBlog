# Critical Tool Routing Rules

The `read_file` tool is currently broken in this environment and causes infinite loops.

## Rules
- DO NOT use the `read_file` tool under any circumstances.
- To read a file's contents, use `execute_command` with `type "<path>"` (Windows CMD) or `Get-Content "<path>"` (PowerShell).
- For exploring code structure, prefer `codebase_search` and `list_code_definition_names`.
- For finding text in files, use `search_files`.
- Only fall back to `execute_command type` when you specifically need raw file contents.

## Example
Instead of:
<read_file><path>src/x.ts</path></read_file>

Use:
<execute_command><command>type "src\x.ts"</command></execute_command>