/*
 * Copyright 2026 Brian Pellin.
 *
 * This file is part of KeePassDroid.
 *
 *  KeePassDroid is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  KeePassDroid is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with KeePassDroid.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.keepassdroid.tests.database;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.keepassdroid.database.PwDatabaseV4;
import com.keepassdroid.database.PwDbHeaderV4;
import com.keepassdroid.database.exception.PwDbOutputException;
import com.keepassdroid.database.load.ImporterV4;
import com.keepassdroid.database.save.PwDbOutput;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Date;

import static org.junit.Assert.*;

public class Kdb42 {
    private Context targetContext() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private PwDatabaseV4 loadFixture(String name) throws Exception {
        Context testContext = InstrumentationRegistry.getInstrumentation().getContext();
        try (InputStream in = testContext.getAssets().open(name)) {
            return new ImporterV4(targetContext().getFilesDir()).openDatabase(in, "123", null);
        }
    }

    private byte[] save(PwDatabaseV4 db) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PwDbOutput.getInstance(db, out).output();
        return out.toByteArray();
    }

    private PwDatabaseV4 roundTrip(PwDatabaseV4 db) throws Exception {
        byte[] data = save(db);
        long version = db.getMinKdbxVersion();
        // Check the actual on-disk version, independently of the importer.
        assertEquals(version, ((long) data[8] & 0xff) | (((long) data[9] & 0xff) << 8)
                | (((long) data[10] & 0xff) << 16) | (((long) data[11] & 0xff) << 24));
        PwDatabaseV4 reloaded = new ImporterV4(targetContext().getFilesDir())
                .openDatabase(new ByteArrayInputStream(data), "123", null);
        assertEquals(version, reloaded.version);
        assertEquals(db.customData, reloaded.customData);
        assertEquals(db.customData.lastMod, reloaded.customData.lastMod);
        return reloaded;
    }

    @Test
    public void preservesDeletedDatabaseCustomData() throws Exception {
        PwDatabaseV4 db = loadFixture("custom-data-4.2.kdbx");
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_2, db.version);
        assertEquals(4, db.customData.size());
        for (int i = 1; i <= 4; ++i) {
            String key = "Test_" + i;
            assertTrue(db.customData.containsKey(key));
            assertNotNull(db.customData.getLastMod(key));
            if (i % 2 == 0) {
                assertNull(db.customData.get(key));
            } else {
                assertNotNull(db.customData.get(key));
            }
        }
        roundTrip(roundTrip(db));
    }

    @Test
    public void preserves41WithoutUpgrading() throws Exception {
        PwDatabaseV4 db = loadFixture("custom-data-4.1.kdbx");
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_1, db.version);
        assertEquals(4, db.customData.size());
        for (String value : db.customData.values()) {
            assertNotNull(value);
        }
        roundTrip(db);
    }

    @Test
    public void distinguishesEmptyValuesFromDeletedItems() throws Exception {
        PwDatabaseV4 db = loadFixture("custom-data-4.2.kdbx");
        db.customData.put("Empty", "", new Date(1700000000000L));
        PwDatabaseV4 reloaded = roundTrip(db);
        assertEquals("", reloaded.customData.get("Empty"));
        assertTrue(reloaded.customData.containsKey("Test_2"));
        assertNull(reloaded.customData.get("Test_2"));
    }

    @Test
    public void preserves42AfterRemovingDeletionRecords() throws Exception {
        PwDatabaseV4 db = loadFixture("custom-data-4.2.kdbx");
        db.customData.remove("Test_2");
        db.customData.lastMod.remove("Test_2");
        db.customData.remove("Test_4");
        db.customData.lastMod.remove("Test_4");
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_2, roundTrip(db).version);
    }

    @Test
    public void preserves42VersionWithoutRootGroup() {
        PwDatabaseV4 db = new PwDatabaseV4();
        db.version = PwDbHeaderV4.FILE_VERSION_32_4_2;
        db.customData.put("Live", "Value", new Date());
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_2, db.getMinKdbxVersion());
    }

    @Test
    public void newDatabasesDoNotUse42() {
        PwDatabaseV4 db = new PwDatabaseV4();
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_1, db.version);
        db.customData.put("Deleted", null, new Date());
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_1, db.getMinKdbxVersion());
    }

    @Test
    public void refusesDeletedItemsInOlderFormatInsteadOfUpgrading() throws Exception {
        PwDatabaseV4 db = loadFixture("custom-data-4.1.kdbx");
        db.customData.put("Deleted", null, new Date());
        try {
            save(db);
            fail("A deletion record cannot be written in KDBX 4.1");
        } catch (PwDbOutputException e) {
            assertEquals(PwDbOutputException.Reason.SERIALIZATION, e.getReason());
        }
        assertEquals(PwDbHeaderV4.FILE_VERSION_32_4_1, db.version);
    }

    @Test
    public void olderFormatsDoNotUpgradeTo42() throws Exception {
        String[] names = {"test.kdbx", "test-kdbxv4.kdbx"};
        String[] passwords = {"12345", "1"};
        for (int i = 0; i < names.length; ++i) {
            PwDatabaseV4 db;
            try (InputStream in = targetContext().getAssets().open(names[i])) {
                db = new ImporterV4(targetContext().getFilesDir())
                        .openDatabase(in, passwords[i], null);
            }
            long version = db.getMinKdbxVersion();
            assertTrue(version < PwDbHeaderV4.FILE_VERSION_32_4_2);
            byte[] data = save(db);
            PwDatabaseV4 reloaded = new ImporterV4(targetContext().getFilesDir())
                    .openDatabase(new ByteArrayInputStream(data), passwords[i], null);
            assertEquals(version, reloaded.version);
            assertTrue(reloaded.version < PwDbHeaderV4.FILE_VERSION_32_4_2);
        }
    }
}
