package com.limelight.computers;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.limelight.LimeLog;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvHTTP;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.LinkedList;
import java.util.List;

public class LegacyDatabaseReader {
    private static final String COMPUTER_DB_NAME = "computers.db";
    private static final String COMPUTER_TABLE_NAME = "Computers";

    private static final String ADDRESS_PREFIX = "ADDRESS_PREFIX__";

    private static ComputerDetails.AddressTuple readLegacyAddress(Cursor c, int columnIndex,
                                                                  String label, String computerName) {
        try {
            byte[] rawAddress = c.getBlob(columnIndex);
            if (rawAddress != null) {
                try {
                    ComputerDetails.AddressTuple tuple = new ComputerDetails.AddressTuple(
                            InetAddress.getByAddress(rawAddress).getHostAddress(),
                            NvHTTP.DEFAULT_HTTP_PORT);
                    LimeLog.warning("DB: Legacy " + label + " address for " + computerName);
                    return tuple;
                } catch (UnknownHostException ignored) {
                    // Fall through to legacy string format.
                }
            }
        } catch (RuntimeException ignored) {
            // Column may hold TEXT instead of BLOB; fall through to string parsing.
        }

        try {
            String stringData = c.getString(columnIndex);
            if (stringData != null && stringData.startsWith(ADDRESS_PREFIX)) {
                return new ComputerDetails.AddressTuple(
                        stringData.substring(ADDRESS_PREFIX.length()),
                        NvHTTP.DEFAULT_HTTP_PORT);
            }
        } catch (RuntimeException ignored) {
        }
        LimeLog.severe("DB: Corrupted " + label + " address for " + computerName);
        return null;
    }

    private static ComputerDetails getComputerFromCursor(Cursor c) {
        ComputerDetails details = new ComputerDetails();

        details.name = c.getString(0);
        details.uuid = c.getString(1);
        details.localAddress = readLegacyAddress(c, 2, "local", details.name);
        details.remoteAddress = readLegacyAddress(c, 3, "remote", details.name);

        details.manualAddress = details.remoteAddress;

        details.macAddress = c.getString(4);

        details.state = ComputerDetails.State.UNKNOWN;

        return details;
    }

    private static List<ComputerDetails> getAllComputers(SQLiteDatabase db) {
        try (final Cursor c = db.rawQuery("SELECT * FROM " + COMPUTER_TABLE_NAME, null)) {
            if (c.getColumnCount() < 5) {
                throw new IllegalStateException("Unexpected legacy computer schema");
            }
            LinkedList<ComputerDetails> computerList = new LinkedList<>();
            while (c.moveToNext()) {
                try {
                    ComputerDetails details = getComputerFromCursor(c);

                    if (details.uuid == null) {
                        continue;
                    }

                    computerList.add(details);
                } catch (RuntimeException e) {
                    LimeLog.severe("DB: Skipping malformed legacy computer entry: " + e);
                }
            }

            return computerList;
        }
    }

    public static List<ComputerDetails> migrateAllComputers(Context c) {
        List<ComputerDetails> computerList;
        try (final SQLiteDatabase computerDb = SQLiteDatabase.openDatabase(
                c.getDatabasePath(COMPUTER_DB_NAME).getPath(),
                null, SQLiteDatabase.OPEN_READONLY)
        ) {
            computerList = getAllComputers(computerDb);
        } catch (RuntimeException e) {
            LimeLog.warning("DB: Failed to read legacy database " + COMPUTER_DB_NAME + ": " + e);
            return new LinkedList<ComputerDetails>();
        }
        c.deleteDatabase(COMPUTER_DB_NAME);
        return computerList;
    }
}