package till.edu.quanlyphongtro;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class TroDatabase extends SQLiteOpenHelper {
    public TroDatabase(Context context) {
        super(context, "quan_ly_phong_tro.db", null, 8);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE rooms (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, rent INTEGER NOT NULL, note TEXT, occupied INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE tenants (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, phone TEXT, room_id INTEGER NOT NULL, move_in TEXT, contract_end TEXT, deposit INTEGER NOT NULL DEFAULT 0, is_renting INTEGER NOT NULL DEFAULT 1, residence_registered INTEGER NOT NULL DEFAULT 0, residence_registered_date TEXT, gender TEXT NOT NULL DEFAULT 'Chưa cập nhật', FOREIGN KEY(room_id) REFERENCES rooms(_id))");
        db.execSQL("CREATE TABLE invoices (_id INTEGER PRIMARY KEY AUTOINCREMENT, room_id INTEGER NOT NULL, month INTEGER NOT NULL, year INTEGER NOT NULL, electricity INTEGER NOT NULL, water INTEGER NOT NULL, total INTEGER NOT NULL, paid INTEGER NOT NULL DEFAULT 0, electricity_old INTEGER NOT NULL DEFAULT 0, electricity_new INTEGER NOT NULL DEFAULT 0, water_old INTEGER NOT NULL DEFAULT 0, water_new INTEGER NOT NULL DEFAULT 0, rent INTEGER NOT NULL DEFAULT 0, electricity_rate INTEGER NOT NULL DEFAULT 0, water_rate INTEGER NOT NULL DEFAULT 0, trash_fee INTEGER NOT NULL DEFAULT 0, internet_fee INTEGER NOT NULL DEFAULT 0, other_fee INTEGER NOT NULL DEFAULT 0, paid_date TEXT, UNIQUE(room_id, month, year), FOREIGN KEY(room_id) REFERENCES rooms(_id))");
        createSettingsTable(db);
        createMetadataTable(db);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE tenants ADD COLUMN is_renting INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE tenants ADD COLUMN residence_registered INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE tenants ADD COLUMN residence_registered_date TEXT");
            db.execSQL("UPDATE tenants SET is_renting=0 WHERE name IN ('Lý Văn Long','Mai Thị Lan')");
            db.execSQL("UPDATE tenants SET residence_registered=1 WHERE name IN ('Nguyễn Văn An','Trần Thị Bình','Lê Hoàng Cường','Phạm Thị Dung','Phạm Minh Đức','Võ Thị Em','Đặng Thị Phương','Hoàng Văn Giang','Bùi Thị Hạnh','Ngô Quang Huy','Lý Văn Long','Mai Thị Lan')");
        }
        if (oldVersion < 3) createSettingsTable(db);
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE invoices ADD COLUMN electricity_old INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN electricity_new INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN water_old INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN water_new INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN rent INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN electricity_rate INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN water_rate INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN trash_fee INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN internet_fee INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN other_fee INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE invoices ADD COLUMN paid_date TEXT");
            db.execSQL("UPDATE invoices SET electricity_new=electricity, water_new=water");
        }
        if (oldVersion < 5) createMetadataTable(db);
        if (oldVersion < 6) migrateTenantGender(db);
        if (oldVersion < 7) repairSampleInvoicesIfPresent(db);
        if (oldVersion < 8) repairKnownNovemberSampleInvoices(db);
    }

    private void repairKnownNovemberSampleInvoices(SQLiteDatabase db) {
        Cursor cursor = db.rawQuery(
                "SELECT invoices._id, rooms.name, invoices.electricity, invoices.water, "
                        + "invoices.total, rooms.rent FROM invoices "
                        + "INNER JOIN rooms ON invoices.room_id=rooms._id "
                        + "WHERE invoices.year=2026 AND invoices.month=11 "
                        + "AND rooms.name IN ('Phòng 101','Phòng 103','Phòng 104')", null);
        while (cursor.moveToNext()) {
            String roomName = cursor.getString(1);
            long electricityUsed = cursor.getLong(2);
            long waterUsed = cursor.getLong(3);
            long total = cursor.getLong(4);
            long rent = cursor.getLong(5);
            long electricityOld;
            long electricityNew;
            long waterOld;
            long waterNew;
            if ("Phòng 101".equals(roomName) && electricityUsed == 122
                    && waterUsed == 7 && total == 3102000) {
                electricityOld = 1078;
                electricityNew = 1200;
                waterOld = 78;
                waterNew = 85;
            } else if ("Phòng 103".equals(roomName) && electricityUsed == 86
                    && waterUsed == 6 && total == 2761000) {
                electricityOld = 1301;
                electricityNew = 1387;
                waterOld = 135;
                waterNew = 141;
            } else if ("Phòng 104".equals(roomName) && electricityUsed == 195
                    && waterUsed == 13 && total == 3477500) {
                electricityOld = 2763;
                electricityNew = 2958;
                waterOld = 178;
                waterNew = 191;
            } else {
                continue;
            }

            long remainingFees = Math.max(0, total - rent
                    - electricityUsed * 3500L - waterUsed * 15000L);
            long trashFee = Math.min(20000L, remainingFees);
            long internetFee = Math.min(50000L, remainingFees - trashFee);
            long otherFee = remainingFees - trashFee - internetFee;
            ContentValues values = new ContentValues();
            values.put("electricity_old", electricityOld);
            values.put("electricity_new", electricityNew);
            values.put("water_old", waterOld);
            values.put("water_new", waterNew);
            values.put("rent", rent);
            values.put("electricity_rate", 3500);
            values.put("water_rate", 15000);
            values.put("trash_fee", trashFee);
            values.put("internet_fee", internetFee);
            values.put("other_fee", otherFee);
            db.update("invoices", values, "_id=?",
                    new String[]{String.valueOf(cursor.getLong(0))});
        }
        cursor.close();
    }

    private void repairSampleInvoicesIfPresent(SQLiteDatabase db) {
        Cursor marker = db.rawQuery(
                "SELECT value FROM app_metadata WHERE key='report_sample_seeded'", null);
        boolean isSample = marker.moveToFirst() && "sample_data".equals(marker.getString(0));
        marker.close();
        if (isSample) repairSampleInvoiceDetails(db);
    }

    private void repairSampleInvoiceDetails(SQLiteDatabase db) {
        java.util.HashMap<String, Long> lastElectricity = new java.util.HashMap<>();
        java.util.HashMap<String, Long> lastWater = new java.util.HashMap<>();
        Cursor invoices = db.rawQuery(
                "SELECT invoices._id, rooms.name, invoices.electricity, invoices.water, "
                        + "invoices.total, rooms.rent FROM invoices "
                        + "INNER JOIN rooms ON invoices.room_id=rooms._id "
                        + "ORDER BY rooms.name, invoices.year, invoices.month", null);
        while (invoices.moveToNext()) {
            long invoiceId = invoices.getLong(0);
            String roomName = invoices.getString(1);
            long electricityUsed = invoices.getLong(2);
            long waterUsed = invoices.getLong(3);
            long total = invoices.getLong(4);
            long rent = invoices.getLong(5);

            long electricityOld = lastElectricity.containsKey(roomName)
                    ? lastElectricity.get(roomName) : sampleBaseReading(roomName, true);
            long waterOld = lastWater.containsKey(roomName)
                    ? lastWater.get(roomName) : sampleBaseReading(roomName, false);
            long electricityNew = electricityOld + electricityUsed;
            long waterNew = waterOld + waterUsed;
            lastElectricity.put(roomName, electricityNew);
            lastWater.put(roomName, waterNew);

            long remainingFees = Math.max(0, total - rent
                    - electricityUsed * 3500L - waterUsed * 15000L);
            long trashFee = Math.min(20000L, remainingFees);
            long internetFee = Math.min(50000L, remainingFees - trashFee);
            long otherFee = remainingFees - trashFee - internetFee;

            ContentValues values = new ContentValues();
            values.put("electricity_old", electricityOld);
            values.put("electricity_new", electricityNew);
            values.put("water_old", waterOld);
            values.put("water_new", waterNew);
            values.put("rent", rent);
            values.put("electricity_rate", 3500);
            values.put("water_rate", 15000);
            values.put("trash_fee", trashFee);
            values.put("internet_fee", internetFee);
            values.put("other_fee", otherFee);
            db.update("invoices", values, "_id=?",
                    new String[]{String.valueOf(invoiceId)});
        }
        invoices.close();
    }

    private long sampleBaseReading(String roomName, boolean electricity) {
        if ("Phòng 101".equals(roomName)) return electricity ? 892 : 70;
        if ("Phòng 103".equals(roomName)) return electricity ? 1105 : 122;
        if ("Phòng 104".equals(roomName)) return electricity ? 2410 : 151;
        String digits = roomName.replaceAll("\\D", "");
        int roomNumber = digits.isEmpty() ? 0 : Integer.parseInt(digits);
        int roomSuffix = roomNumber % 100;
        return electricity ? 1000L + roomSuffix * 37L : 60L + roomSuffix * 8L;
    }

    private void migrateTenantGender(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE tenants ADD COLUMN gender TEXT NOT NULL DEFAULT 'Chưa cập nhật'");
        Cursor tenants = db.rawQuery("SELECT _id,name FROM tenants", null);
        java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
        java.util.ArrayList<String> genders = new java.util.ArrayList<>();
        while (tenants.moveToNext()) {
            ids.add(tenants.getLong(0));
            genders.add(inferGender(tenants.getString(1)));
        }
        tenants.close();
        for (int i = 0; i < ids.size(); i++) {
            ContentValues values = new ContentValues();
            values.put("gender", genders.get(i));
            db.update("tenants", values, "_id=?", new String[]{String.valueOf(ids.get(i))});
        }
    }

    private String inferGender(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "Chưa cập nhật";
        String normalized = java.text.Normalizer.normalize(fullName,
                java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT);
        String[] words = normalized.trim().split("\\s+");
        for (String word : words) {
            if ("thi".equals(word)) return "Nữ";
            if ("van".equals(word) || "quang".equals(word)) return "Nam";
        }
        String givenName = words[words.length - 1];
        String[] femaleNames = {"dung", "hanh", "lan", "phuong", "khanh", "thao",
                "linh", "hoa", "ngoc", "yen", "thu", "trang", "nga", "huong",
                "my", "diem", "ha", "han", "trinh", "em"};
        String[] maleNames = {"an", "cuong", "huy", "long", "duc", "giang",
                "tuan", "hung", "thang", "phuc", "dat", "son", "khoa", "bao"};
        for (String name : femaleNames) if (name.equals(givenName)) return "Nữ";
        for (String name : maleNames) if (name.equals(givenName)) return "Nam";
        return "Chưa cập nhật";
    }

    private void createMetadataTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS app_metadata (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)");
    }

    private void createSettingsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE app_settings (_id INTEGER PRIMARY KEY CHECK(_id=1), electricity INTEGER NOT NULL, water INTEGER NOT NULL, trash INTEGER NOT NULL, internet INTEGER NOT NULL, collection_day INTEGER NOT NULL, contract_notice_days INTEGER NOT NULL, residence_notice_days INTEGER NOT NULL)");
    }

    public void syncReportRooms() {
        String[][] rows = {
                {"Phòng 101", "2500000", "1", "Tầng 1"},
                {"Phòng 102", "2300000", "0", "Tầng 1"},
                {"Phòng 103", "2300000", "1", "Tầng 1"},
                {"Phòng 104", "2500000", "1", "Tầng 1, phòng đôi"},
                {"Phòng 201", "2800000", "1", "Tầng 2, có ban công"},
                {"Phòng 202", "2800000", "1", "Tầng 2, phòng đôi"},
                {"Phòng 203", "2800000", "1", "Tầng 2"},
                {"Phòng 204", "2800000", "1", "Tầng 2, có ban công"},
                {"Phòng 301", "3000000", "0", "Tầng 3, có máy lạnh"},
                {"Phòng 302", "3000000", "1", "Tầng 3, có máy lạnh"},
                {"Phòng 303", "3000000", "0", "Tầng 3, có máy lạnh"},
                {"Phòng 304", "3000000", "1", "Tầng 3, có máy lạnh"}
        };
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (String[] row : rows) {
                ContentValues values = new ContentValues();
                values.put("rent", Long.parseLong(row[1]));
                values.put("occupied", Integer.parseInt(row[2]));
                values.put("note", row[3]);
                int updated = db.update("rooms", values, "name=?", new String[]{row[0]});
                if (updated == 0) {
                    values.put("name", row[0]);
                    db.insertWithOnConflict("rooms", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public boolean hasRooms() {
        Cursor cursor = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM rooms", null);
        boolean result = cursor.moveToFirst() && cursor.getInt(0) > 0;
        cursor.close();
        return result;
    }

    public void seedReportSample() {
        SQLiteDatabase db = getWritableDatabase();
        Cursor seedMarker = db.rawQuery("SELECT 1 FROM app_metadata WHERE key='report_sample_seeded'", null);
        boolean alreadySeeded = seedMarker.moveToFirst();
        seedMarker.close();
        if (alreadySeeded) return;

        Cursor roomCount = db.rawQuery("SELECT COUNT(*) FROM rooms", null);
        int existingRooms = roomCount.moveToFirst() ? roomCount.getInt(0) : 0;
        roomCount.close();
        Cursor tenantCount = db.rawQuery("SELECT COUNT(*) FROM tenants", null);
        int existingTenants = tenantCount.moveToFirst() ? tenantCount.getInt(0) : 0;
        tenantCount.close();
        Cursor invoiceCount = db.rawQuery("SELECT COUNT(*) FROM invoices", null);
        int existingInvoices = invoiceCount.moveToFirst() ? invoiceCount.getInt(0) : 0;
        invoiceCount.close();
        db.beginTransaction();
        try {
            if (existingRooms > 0 || existingTenants > 0 || existingInvoices > 0) {
                ContentValues markerValue = new ContentValues();
                markerValue.put("key", "report_sample_seeded");
                markerValue.put("value", "existing_data");
                db.insertWithOnConflict("app_metadata", null, markerValue, SQLiteDatabase.CONFLICT_REPLACE);
                db.setTransactionSuccessful();
                return;
            }
            db.delete("sqlite_sequence", "name='rooms'", null);
            String[][] rooms = {
                    {"Phòng 101","2500000","1","Tầng 1"}, {"Phòng 102","2300000","0","Tầng 1"},
                    {"Phòng 103","2300000","1","Tầng 1"}, {"Phòng 104","2500000","1","Tầng 1, phòng đôi"},
                    {"Phòng 201","2800000","1","Tầng 2, có ban công"}, {"Phòng 202","2800000","1","Tầng 2, phòng đôi"},
                    {"Phòng 203","2800000","1","Tầng 2"}, {"Phòng 204","2800000","1","Tầng 2, có ban công"},
                    {"Phòng 301","3000000","0","Tầng 3, có máy lạnh"}, {"Phòng 302","3000000","1","Tầng 3, có máy lạnh"},
                    {"Phòng 303","3000000","0","Tầng 3, có máy lạnh"}, {"Phòng 304","3000000","1","Tầng 3, có máy lạnh"}
            };
            for (String[] row : rooms) {
                ContentValues v = new ContentValues();
                v.put("name", row[0]); v.put("rent", Long.parseLong(row[1]));
                v.put("occupied", Integer.parseInt(row[2])); v.put("note", row[3]);
                if (db.update("rooms", v, "name=?", new String[]{row[0]}) == 0) {
                    db.insertOrThrow("rooms", null, v);
                }
            }
            String[][] tenants = {
                    {"Nguyễn Văn An","0900000101","1","2026-03-01","2027-03-01","2500000"},
                    {"Trần Thị Bình","0900000103","3","2026-02-15","2027-02-15","2300000"},
                    {"Lê Hoàng Cường","0900000104","4","2026-04-01","2027-04-01","2500000"},
                    {"Phạm Thị Dung","0900000114","4","2026-04-01","2027-04-01","0"},
                    {"Phạm Minh Đức","0900000201","5","2025-12-24","2026-12-30","2800000"},
                    {"Võ Thị Em","0900000202","6","2026-06-01","2027-06-01","2800000"},
                    {"Đặng Thị Phương","0900000212","6","2026-06-01","2027-06-01","0"},
                    {"Hoàng Văn Giang","0900000203","7","2026-05-10","2027-05-10","2800000"},
                    {"Bùi Thị Hạnh","0900000204","8","2026-03-27","2026-12-27","2800000"},
                    {"Ngô Quang Huy","0900000302","10","2026-07-01","2027-07-01","3000000"},
                    {"Đỗ Thị Khánh","0900000304","12","2026-12-09","2027-12-09","3000000"},
                    {"Lý Văn Long","0900000102","2","2025-10-01","2026-09-30","2300000"},
                    {"Mai Thị Lan","0900000301","9","2025-12-01","2026-05-31","3000000"}
            };
            String[] roomNamesById = {"Phòng 101","Phòng 102","Phòng 103","Phòng 104","Phòng 201","Phòng 202",
                    "Phòng 203","Phòng 204","Phòng 301","Phòng 302","Phòng 303","Phòng 304"};
            for (String[] row : tenants) {
                Cursor existingTenant = db.rawQuery("SELECT 1 FROM tenants WHERE name=? LIMIT 1", new String[]{row[0]});
                boolean alreadyExists = existingTenant.moveToFirst();
                existingTenant.close();
                if (alreadyExists) continue;
                int roomIndex = Integer.parseInt(row[2]) - 1;
                Cursor room = db.rawQuery("SELECT _id FROM rooms WHERE name=?",
                        new String[]{roomNamesById[roomIndex]});
                if (!room.moveToFirst()) {
                    room.close();
                    continue;
                }
                long roomId = room.getLong(0);
                room.close();
                ContentValues v = new ContentValues();
                v.put("name", row[0]); v.put("phone", row[1]); v.put("room_id", roomId);
                v.put("move_in", row[3]); v.put("contract_end", row[4]); v.put("deposit", Long.parseLong(row[5]));
                v.put("gender", inferGender(row[0]));
                boolean formerTenant = row[0].equals("Lý Văn Long") || row[0].equals("Mai Thị Lan");
                v.put("is_renting", formerTenant ? 0 : 1);
                v.put("residence_registered", row[0].equals("Đỗ Thị Khánh") ? 0 : 1);
                db.insertOrThrow("tenants", null, v);
            }
            String[][] invoices = {
                    {"2","8","2026","103","6","2793900","1"},
                    {"1","9","2026","88","4","2916400","1"},{"2","9","2026","124","7","2877200","1"},
                    {"3","9","2026","113","6","2826900","1"},{"4","9","2026","175","14","3373500","1"},
                    {"5","9","2026","74","6","3198200","1"},{"6","9","2026","166","11","3571800","1"},
                    {"7","9","2026","124","6","3363200","1"},{"8","9","2026","95","8","3295500","1"},
                    {"10","9","2026","97","8","3532100","1"},
                    {"1","10","2026","98","4","2949400","1"},{"3","10","2026","83","7","2741900","1"},
                    {"4","10","2026","178","13","3369400","1"},{"5","10","2026","75","8","3229500","1"},
                    {"6","10","2026","148","13","3540400","1"},{"7","10","2026","93","7","3274900","1"},
                    {"8","10","2026","105","7","3314500","1"},{"10","10","2026","121","8","3611300","1"},
                    {"1","11","2026","122","7","3102000","1"},{"3","11","2026","86","6","2761000","1"},
                    {"4","11","2026","195","13","3477500","0"},{"5","11","2026","104","6","3324000","1"},
                    {"6","11","2026","169","8","3581500","0"},{"7","11","2026","97","4","3269500","0"},
                    {"8","11","2026","125","4","3367500","1"},{"10","11","2026","101","7","3558500","0"}
            };
            for (String[] row : invoices) {
                Cursor room = db.rawQuery("SELECT _id FROM rooms WHERE name=?",
                        new String[]{roomNamesById[Integer.parseInt(row[0]) - 1]});
                if (!room.moveToFirst()) {
                    room.close();
                    continue;
                }
                long roomId = room.getLong(0);
                room.close();
                ContentValues v = new ContentValues();
                v.put("room_id", roomId); v.put("month", Integer.parseInt(row[1]));
                v.put("year", Integer.parseInt(row[2])); v.put("electricity", Long.parseLong(row[3]));
                v.put("water", Long.parseLong(row[4])); v.put("total", Long.parseLong(row[5]));
                v.put("paid", Integer.parseInt(row[6]));
                db.insertWithOnConflict("invoices", null, v, SQLiteDatabase.CONFLICT_IGNORE);
            }
            repairSampleInvoiceDetails(db);
            ContentValues markerValue = new ContentValues();
            markerValue.put("key", "report_sample_seeded");
            markerValue.put("value", "sample_data");
            db.insertWithOnConflict("app_metadata", null, markerValue, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void completeReportImageSample() {
        SQLiteDatabase db = getWritableDatabase();
        Cursor count = db.rawQuery("SELECT COUNT(*) FROM rooms", null);
        int existing = count.moveToFirst() ? count.getInt(0) : 0;
        count.close();
        if (existing != 5) return;

        addRoom("Phòng 302", 3000000, "Dữ liệu mẫu");
        addRoom("Phòng 303", 2800000, "Dữ liệu mẫu");
        addRoom("Phòng 304", 2600000, "Dữ liệu mẫu");
        addRoom("Phòng 305", 2500000, "Dữ liệu mẫu");
        addRoom("Phòng 401", 3200000, "Dữ liệu mẫu");
        addRoom("Phòng 402", 3000000, "Dữ liệu mẫu");
        addRoom("Phòng 403", 2800000, "Dữ liệu mẫu");

        db.execSQL("UPDATE rooms SET occupied=1 WHERE name IN ('Phòng 101','Phòng 201','Phòng 202','Phòng 302','Phòng 303','Phòng 304','Phòng 305','Phòng 401','Phòng 402')");
        java.util.Calendar today = java.util.Calendar.getInstance();
        int month = today.get(java.util.Calendar.MONTH) + 1;
        int year = today.get(java.util.Calendar.YEAR);
        String[] sampleRooms = {"Phòng 102", "Phòng 201", "Phòng 202", "Phòng 301"};
        for (String roomName : sampleRooms) {
            Cursor room = db.rawQuery("SELECT _id FROM rooms WHERE name=?", new String[]{roomName});
            if (room.moveToFirst()) {
                boolean paid = roomName.equals("Phòng 301");
                ContentValues invoice = new ContentValues();
                invoice.put("room_id", room.getLong(0));
                invoice.put("month", month);
                invoice.put("year", year);
                invoice.put("electricity", 85);
                invoice.put("water", 7);
                invoice.put("total", paid ? 25000000 : 2972500);
                invoice.put("paid", paid ? 1 : 0);
                db.insert("invoices", null, invoice);
            }
            room.close();
        }
    }

    public long addRoom(String name, long rent, String note) {
        ContentValues values = new ContentValues();
        values.put("name", name); values.put("rent", rent); values.put("note", note);
        return getWritableDatabase().insert("rooms", null, values);
    }

    public boolean updateRoom(long id, String name, long rent, String note) {
        ContentValues values = new ContentValues();
        values.put("name", name); values.put("rent", rent); values.put("note", note);
        return getWritableDatabase().update("rooms", values, "_id=?", new String[]{String.valueOf(id)}) > 0;
    }

    public Cursor rooms() {
        return rooms("Tất cả");
    }

    public Cursor rooms(String filter) {
        return rooms(filter, "");
    }

    public Cursor rooms(String filter, String query) {
        StringBuilder sql = new StringBuilder("SELECT _id,name,rent,note,occupied FROM rooms WHERE 1=1");
        java.util.ArrayList<String> args = new java.util.ArrayList<>();
        if (!"Tất cả".equals(filter)) sql.append(" AND occupied=").append("Trống".equals(filter) ? "0" : "1");
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND name LIKE ?");
            args.add("%" + query.trim() + "%");
        }
        sql.append(" ORDER BY name");
        return getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
    }

    public Cursor roomDetails(long roomId) {
        return getReadableDatabase().rawQuery(
                "SELECT name,rent,note,occupied FROM rooms WHERE _id=?", new String[]{String.valueOf(roomId)});
    }

    public Cursor roomTenants(long roomId) {
        return getReadableDatabase().rawQuery(
                "SELECT name,contract_end FROM tenants WHERE room_id=? AND is_renting=1 ORDER BY name",
                new String[]{String.valueOf(roomId)});
    }

    public Cursor roomInvoices(long roomId) {
        return getReadableDatabase().rawQuery(
                "SELECT month,year,total,paid FROM invoices WHERE room_id=? ORDER BY year DESC,month DESC LIMIT 5",
                new String[]{String.valueOf(roomId)});
    }

    public Cursor tenants(String status) {
        String where = "Tất cả".equals(status) ? "" : " WHERE tenants.is_renting=" + ("Đang ở".equals(status) ? "1" : "0");
        return getReadableDatabase().rawQuery(
                "SELECT tenants.name, tenants.phone, rooms.name, tenants.move_in, tenants.contract_end, tenants.deposit, "
                        + "tenants.is_renting, tenants.residence_registered, tenants.residence_registered_date, tenants._id, tenants.room_id, tenants.gender "
                        + "FROM tenants INNER JOIN rooms ON tenants.room_id=rooms._id" + where + " ORDER BY tenants.name", null);
    }

    public Cursor settings() {
        return getReadableDatabase().rawQuery("SELECT electricity,water,trash,internet,collection_day,contract_notice_days,residence_notice_days FROM app_settings WHERE _id=1", null);
    }

    public void saveSettings(int electricity, int water, int trash, int internet,
                             int collectionDay, int contractDays, int residenceDays) {
        ContentValues values = new ContentValues();
        values.put("_id", 1); values.put("electricity", electricity); values.put("water", water);
        values.put("trash", trash); values.put("internet", internet); values.put("collection_day", collectionDay);
        values.put("contract_notice_days", contractDays); values.put("residence_notice_days", residenceDays);
        getWritableDatabase().insertWithOnConflict("app_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Cursor tenantAlertCounts(int contractDays, int residenceDays) {
        return getReadableDatabase().rawQuery(
                "SELECT SUM(CASE WHEN is_renting=1 AND julianday(contract_end)-julianday(date('now')) <= ? THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN is_renting=1 AND residence_registered=0 AND julianday(date('now'))-julianday(move_in)>=? THEN 1 ELSE 0 END) FROM tenants",
                new String[]{String.valueOf(contractDays), String.valueOf(residenceDays)});
    }

    public Cursor tenantsNeedingAttention(int contractDays, int residenceDays) {
        return getReadableDatabase().rawQuery(
                "SELECT _id FROM tenants WHERE is_renting=1 AND ((julianday(contract_end)-julianday(date('now')) <= ?) "
                        + "OR (residence_registered=0 AND julianday(date('now'))-julianday(move_in)>=?))",
                new String[]{String.valueOf(contractDays), String.valueOf(residenceDays)});
    }

    public boolean hasUnpaidInvoices(long roomId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM invoices WHERE room_id=? AND paid=0 LIMIT 1",
                new String[]{String.valueOf(roomId)});
        boolean result = c.moveToFirst();
        c.close();
        return result;
    }

    public boolean updateTenant(long tenantId, String name, String phone,
                                String contractEnd, long deposit, String gender) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("phone", phone);
        v.put("contract_end", contractEnd);
        v.put("deposit", deposit);
        v.put("gender", gender);
        return getWritableDatabase().update("tenants", v, "_id=?",
                new String[]{String.valueOf(tenantId)}) > 0;
    }

    public boolean extendTenantContract(long tenantId, String contractEnd) {
        ContentValues v = new ContentValues();
        v.put("contract_end", contractEnd);
        return getWritableDatabase().update("tenants", v, "_id=? AND is_renting=1",
                new String[]{String.valueOf(tenantId)}) > 0;
    }

    public boolean markResidenceRegistered(long tenantId, String registrationDate) {
        ContentValues v = new ContentValues();
        v.put("residence_registered", 1);
        v.put("residence_registered_date", registrationDate);
        return getWritableDatabase().update("tenants", v, "_id=? AND is_renting=1",
                new String[]{String.valueOf(tenantId)}) > 0;
    }

    public boolean checkoutTenant(long tenantId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues tenant = new ContentValues();
        tenant.put("is_renting", 0);
        if (db.update("tenants", tenant, "_id=? AND is_renting=1", new String[]{String.valueOf(tenantId)}) == 0) return false;
        Cursor room = db.rawQuery("SELECT room_id FROM tenants WHERE _id=?", new String[]{String.valueOf(tenantId)});
        if (room.moveToFirst()) {
            long roomId = room.getLong(0);
            Cursor active = db.rawQuery("SELECT 1 FROM tenants WHERE room_id=? AND is_renting=1 LIMIT 1",
                    new String[]{String.valueOf(roomId)});
            boolean occupied = active.moveToFirst();
            active.close();
            ContentValues value = new ContentValues();
            value.put("occupied", occupied ? 1 : 0);
            db.update("rooms", value, "_id=?", new String[]{String.valueOf(roomId)});
        }
        room.close();
        return true;
    }

    public boolean deleteTenant(long tenantId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT is_renting FROM tenants WHERE _id=?",
                new String[]{String.valueOf(tenantId)});
        boolean allowed = c.moveToFirst() && c.getInt(0) == 0;
        c.close();
        return allowed && getWritableDatabase().delete("tenants", "_id=? AND is_renting=0",
                new String[]{String.valueOf(tenantId)}) > 0;
    }

    public boolean isLatestUnpaidInvoice(long invoiceId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT i.room_id FROM invoices i WHERE i._id=? AND i.paid=0 AND NOT EXISTS "
                        + "(SELECT 1 FROM invoices newer WHERE newer.room_id=i.room_id AND "
                        + "(newer.year>i.year OR (newer.year=i.year AND newer.month>i.month)))",
                new String[]{String.valueOf(invoiceId)});
        boolean result = c.moveToFirst();
        c.close();
        return result;
    }

    public boolean updateInvoice(long invoiceId, long electricityOld, long electricityNew,
                                 long waterOld, long waterNew, long otherFee, long total) {
        if (!isLatestUnpaidInvoice(invoiceId) || electricityNew < electricityOld || waterNew < waterOld) return false;
        ContentValues v = new ContentValues();
        v.put("electricity", electricityNew - electricityOld); v.put("water", waterNew - waterOld);
        v.put("electricity_old", electricityOld); v.put("electricity_new", electricityNew);
        v.put("water_old", waterOld); v.put("water_new", waterNew);
        v.put("other_fee", otherFee); v.put("total", total);
        return getWritableDatabase().update("invoices", v, "_id=? AND paid=0",
                new String[]{String.valueOf(invoiceId)}) > 0;
    }

    public boolean deleteInvoice(long invoiceId) {
        return isLatestUnpaidInvoice(invoiceId) && getWritableDatabase().delete("invoices",
                "_id=? AND paid=0", new String[]{String.valueOf(invoiceId)}) > 0;
    }

    public Cursor roomUnpaidCount(long roomId) {
        return getReadableDatabase().rawQuery("SELECT COUNT(*) FROM invoices WHERE room_id=? AND paid=0",
                new String[]{String.valueOf(roomId)});
    }

    public Cursor tenants() {
        return getReadableDatabase().rawQuery(
                "SELECT tenants.name, tenants.phone, rooms.name, tenants.move_in, tenants.contract_end, tenants.deposit, "
                        + "tenants.is_renting, tenants.residence_registered, tenants.residence_registered_date, tenants._id, tenants.room_id, tenants.gender "
                        + "FROM tenants INNER JOIN rooms ON tenants.room_id=rooms._id ORDER BY tenants.name", null);
    }

    public long addTenant(String name, String phone, long roomId, String moveIn, String contractEnd,
                          long deposit, boolean residenceRegistered, String residenceDate, String gender) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("phone", phone);
        values.put("room_id", roomId);
        values.put("move_in", moveIn);
        values.put("contract_end", contractEnd);
        values.put("deposit", deposit);
        values.put("residence_registered", residenceRegistered ? 1 : 0);
        values.put("residence_registered_date", residenceRegistered ? residenceDate : null);
        values.put("gender", gender);
        long id = db.insert("tenants", null, values);
        if (id != -1) {
            ContentValues room = new ContentValues();
            room.put("occupied", 1);
            db.update("rooms", room, "_id=?", new String[]{String.valueOf(roomId)});
        }
        return id;
    }

    public Cursor availableRooms() {
        return getReadableDatabase().rawQuery(
                "SELECT _id, name FROM rooms WHERE occupied=0 ORDER BY name", null);
    }

    public Cursor summary(int month, int year) {
        return getReadableDatabase().rawQuery(
                "SELECT (SELECT COUNT(*) FROM rooms), "
                        + "(SELECT COUNT(*) FROM rooms WHERE occupied=0), "
                        + "(SELECT COALESCE(SUM(total),0) FROM invoices WHERE paid=1 AND month=? AND year=?), "
                        + "(SELECT COALESCE(SUM(total),0) FROM invoices WHERE paid=0)",
                new String[]{String.valueOf(month), String.valueOf(year)});
    }

    public Cursor paidRevenueByMonth() {
        return getReadableDatabase().rawQuery(
                "SELECT year,month,SUM(total) FROM invoices WHERE paid=1 GROUP BY year,month ORDER BY year,month", null);
    }

    public Cursor invoiceRooms() {
        return getReadableDatabase().rawQuery("SELECT _id,name,rent FROM rooms ORDER BY name", null);
    }

    public Cursor occupiedInvoiceRooms() {
        return getReadableDatabase().rawQuery("SELECT _id,name,rent FROM rooms WHERE occupied=1 ORDER BY name", null);
    }

    public Cursor lastMeterReadings(long roomId) {
        return getReadableDatabase().rawQuery(
                "SELECT electricity_new,water_new FROM invoices WHERE room_id=? ORDER BY year DESC,month DESC LIMIT 1",
                new String[]{String.valueOf(roomId)});
    }

    public Cursor invoices() {
        return invoices("Tất cả", "", "Tất cả");
    }

    public Cursor invoices(String roomName, String month, String status) {
        int monthValue = 0;
        if (month != null && !month.isEmpty() && !"Tất cả".equals(month)) {
            try { monthValue = Integer.parseInt(month); } catch (NumberFormatException ignored) { }
        }
        return invoices(roomName, monthValue, 0, status);
    }

    public Cursor invoices(String roomName, int month, int year, String status) {
        StringBuilder sql = new StringBuilder(
                "SELECT invoices._id,rooms.name,invoices.month,invoices.year,invoices.electricity,invoices.water,"
                        + "invoices.total,invoices.paid,invoices.electricity_old,invoices.electricity_new,"
                        + "invoices.water_old,invoices.water_new,invoices.rent,invoices.electricity_rate,"
                        + "invoices.water_rate,invoices.trash_fee,invoices.internet_fee,invoices.other_fee,invoices.paid_date "
                        + "FROM invoices INNER JOIN rooms ON invoices.room_id=rooms._id WHERE 1=1");
        java.util.ArrayList<String> args = new java.util.ArrayList<>();
        if (roomName != null && !roomName.isEmpty() && !"Tất cả".equals(roomName)) {
            sql.append(" AND rooms.name=?"); args.add(roomName);
        }
        if (month > 0) {
            sql.append(" AND invoices.month=?"); args.add(String.valueOf(month));
        }
        if (year > 0) {
            sql.append(" AND invoices.year=?"); args.add(String.valueOf(year));
        }
        if ("Đã thu".equals(status)) sql.append(" AND invoices.paid=1");
        else if ("Chưa thu".equals(status)) sql.append(" AND invoices.paid=0");
        sql.append(" ORDER BY invoices.year DESC,invoices.month DESC,rooms.name");
        return getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
    }

    public int[] latestInvoiceYearMonth() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT year,month FROM invoices ORDER BY year DESC,month DESC LIMIT 1", null);
        int[] result = null;
        if (c.moveToFirst()) {
            result = new int[]{c.getInt(0), c.getInt(1)};
        }
        c.close();
        return result;
    }

    public int[] invoiceStatusCounts(String roomName, int month, int year) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*), "
                        + "COALESCE(SUM(CASE WHEN invoices.paid=0 THEN 1 ELSE 0 END),0), "
                        + "COALESCE(SUM(CASE WHEN invoices.paid=1 THEN 1 ELSE 0 END),0) "
                        + "FROM invoices INNER JOIN rooms ON invoices.room_id=rooms._id WHERE 1=1");
        java.util.ArrayList<String> args = new java.util.ArrayList<>();
        if (roomName != null && !roomName.isEmpty() && !"Tất cả".equals(roomName)) {
            sql.append(" AND rooms.name=?");
            args.add(roomName);
        }
        if (month > 0) {
            sql.append(" AND invoices.month=?");
            args.add(String.valueOf(month));
        }
        if (year > 0) {
            sql.append(" AND invoices.year=?");
            args.add(String.valueOf(year));
        }
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        int[] counts = new int[]{0, 0, 0};
        if (c.moveToFirst()) {
            counts[0] = c.getInt(0);
            counts[1] = c.getInt(1);
            counts[2] = c.getInt(2);
        }
        c.close();
        return counts;
    }

    public long addInvoice(long roomId, int month, int year, long electricity, long water, long total) {
        return addInvoice(roomId, month, year, 0, electricity, 0, water, 0, 0, 0, 0, 0, 0, total);
    }

    public long addInvoice(long roomId, int month, int year, long electricityOld, long electricityNew,
                           long waterOld, long waterNew, long rent, long electricityRate, long waterRate,
                           long trashFee, long internetFee, long otherFee, long total) {
        ContentValues v = new ContentValues();
        v.put("room_id", roomId); v.put("month", month); v.put("year", year);
        v.put("electricity", electricityNew - electricityOld); v.put("water", waterNew - waterOld);
        v.put("electricity_old", electricityOld); v.put("electricity_new", electricityNew);
        v.put("water_old", waterOld); v.put("water_new", waterNew);
        v.put("rent", rent); v.put("electricity_rate", electricityRate); v.put("water_rate", waterRate);
        v.put("trash_fee", trashFee); v.put("internet_fee", internetFee); v.put("other_fee", otherFee);
        v.put("total", total);
        return getWritableDatabase().insert("invoices", null, v);
    }

    public boolean markInvoicePaid(long invoiceId) {
        ContentValues values = new ContentValues();
        values.put("paid", 1);
        values.put("paid_date", new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(new java.util.Date()));
        return getWritableDatabase().update("invoices", values, "_id=? AND paid=0",
                new String[]{String.valueOf(invoiceId)}) > 0;
    }

    public boolean unmarkInvoicePaid(long invoiceId) {
        ContentValues values = new ContentValues();
        values.put("paid", 0); values.putNull("paid_date");
        return getWritableDatabase().update("invoices", values, "_id=? AND paid=1",
                new String[]{String.valueOf(invoiceId)}) > 0;
    }

    public boolean deleteRoom(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor tenants = db.rawQuery("SELECT COUNT(*) FROM tenants WHERE room_id=?",
                    new String[]{String.valueOf(id)});
            boolean hasTenantHistory = tenants.moveToFirst() && tenants.getInt(0) > 0;
            tenants.close();
            if (hasTenantHistory) return false;

            db.delete("invoices", "room_id=?", new String[]{String.valueOf(id)});
            boolean deleted = db.delete("rooms", "_id=?", new String[]{String.valueOf(id)}) > 0;
            if (deleted) db.setTransactionSuccessful();
            return deleted;
        } finally {
            db.endTransaction();
        }
    }
}
