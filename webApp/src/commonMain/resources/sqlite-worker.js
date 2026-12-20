// Runs SQLite for Room on web. Implements the message protocol of androidx's WebWorkerSQLiteDriver:
// https://developer.android.com/reference/kotlin/androidx/sqlite/driver/web/WebWorkerSQLiteDriver
import sqlite3InitModule from "@sqlite.org/sqlite-wasm";

const sqlite3Ready = sqlite3InitModule();
const databases = new Map();
const statements = new Map();
let nextId = 1;

const commands = {
    open(sqlite3, { fileName }) {
        // OPFS needs the COOP/COEP headers. Without them (e.g. dev server) use an in-memory database.
        const db = sqlite3.oo1.OpfsDb
            ? new sqlite3.oo1.OpfsDb(fileName, "c")
            : new sqlite3.oo1.DB(":memory:", "c");
        const databaseId = nextId++;
        databases.set(databaseId, db);
        return { databaseId };
    },

    prepare(sqlite3, { databaseId, sql }) {
        const statement = databases.get(databaseId).prepare(sql);
        const statementId = nextId++;
        statements.set(statementId, statement);
        return {
            statementId,
            parameterCount: statement.parameterCount,
            columnNames: statement.getColumnNames([]),
        };
    },

    step(sqlite3, { statementId, bindings }) {
        const statement = statements.get(statementId);
        const rows = [];
        const columnTypes = [];
        try {
            if (bindings.length > 0) statement.bind(bindings);
            while (statement.step()) {
                if (rows.length === 0) {
                    for (let i = 0; i < statement.columnCount; i++) {
                        columnTypes.push(sqlite3.capi.sqlite3_column_type(statement.pointer, i));
                    }
                }
                rows.push(statement.get([]));
            }
        } finally {
            statement.reset(true);
        }
        return { rows, columnTypes };
    },

    close(sqlite3, { statementId, databaseId }) {
        if (statementId != null) {
            statements.get(statementId)?.finalize();
            statements.delete(statementId);
        }
        if (databaseId != null) {
            databases.get(databaseId)?.close();
            databases.delete(databaseId);
        }
    },
};

self.onmessage = async ({ data: { id, data } }) => {
    try {
        const result = commands[data.cmd](await sqlite3Ready, data);
        // "close" is one-way, the driver does not expect a response.
        if (data.cmd !== "close") self.postMessage({ id, data: result });
    } catch (error) {
        self.postMessage({ id, error: error?.message ?? String(error) });
    }
};
