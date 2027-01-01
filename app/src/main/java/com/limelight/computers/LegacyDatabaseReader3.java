package com.limelight.computers;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.limelight.LimeLog;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvHTTP;

import java.io.ByteArrayInputStream;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.LinkedList;
import java.util.List;

public class LegacyDatabaseReader3 {
    private static final String COMPUTER_DB_NAME = "computers3.db";
    private static final String COMPUTER_TABLE_NAME = "Computers";

    private static final char ADDRESS_DELIMITER = ';';
    private static final char PORT_DELIMITER = '_';

    private static String readNonEmptyString(String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }

        return input;
    }

    private static ComputerDetails.AddressTuple splitAddressToTuple(String input) {
        if (input == null) {
            return null;
        }

        String[] parts = input.split(""+PORT_DELIMITER, -1);
        if (parts.length == 1) {
            return new ComputerDetails.AddressTuple(parts[0], NvHTTP.DEFAULT_HTTP_PORT);
        }
        else {
            int port;
            try {
                port = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                port = NvHTTP.DEFAULT_HTTP_PORT;
            }
            return new ComputerDetails.AddressTuple(parts[0], port);
        }
    }

    private static String splitTupleToAddress(ComputerDetails.AddressTuple tuple) {
        return tuple.address+PORT_DELIMITER+tuple.port;
    }

    private static ComputerDetails getComputerFromCursor(Cursor c) {
        ComputerDetails details = new ComputerDetails();

        details.uuid = c.getString(0);
        details.name = c.getString(1);

        String rawAddresses = c.getString(2);
        String[] addresses = rawAddresses == null
                ? new String[0] : rawAddresses.split(""+ADDRESS_DELIMITER, -1);

        details.localAddress = addresses.length > 0
                ? splitAddressToTuple(readNonEmptyString(addresses[0])) : null;
        details.remoteAddress = addresses.length > 1
                ? splitAddressToTuple(readNonEmptyString(addresses[1])) : null;
        details.manualAddress = addresses.length > 2
                ? splitAddressToTuple(readNonEmptyString(addresses[2])) : null;
        details.ipv6Address = addresses.length > 3
                ? splitAddressToTuple(readNonEmptyString(addresses[3])) : null;

        if (details.remoteAddress != null) {
            details.externalPort = details.remoteAddress.port;
        }
        else {
            details.externalPort = NvHTTP.DEFAULT_HTTP_PORT;
        }

        details.macAddress = c.getString(3);

        try {
            byte[] derCertData = c.getBlob(4);

            if (derCertData != null) {
                details.serverCert = (X509Certificate) CertificateFactory.getInstance("X.509")
                        .generateCertificate(new ByteArrayInputStream(derCertData));
            }
        } catch (CertificateException | RuntimeException e) {
            e.printStackTrace();
        }

        details.state = ComputerDetails.State.UNKNOWN;

        return details;
    }

    public static List<ComputerDetails> getAllComputers(SQLiteDatabase computerDb) {
        try (final Cursor c = computerDb.rawQuery("SELECT * FROM "+COMPUTER_TABLE_NAME, null)) {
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
