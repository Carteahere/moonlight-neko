package com.limelight.binding.input.advance_setting.sqlite;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Vibrator;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.limelight.binding.input.advance_setting.config.PageConfigController;
import com.limelight.binding.input.advance_setting.element.Element;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SuperConfigDatabaseHelper extends SQLiteOpenHelper {
    private static class ExportData {
        int version;
        String settings;
        String elements;
    }

    public class ContentValuesSerializer implements JsonSerializer<ContentValues>, JsonDeserializer<ContentValues> {

        @Override
        public JsonElement serialize(ContentValues src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject jsonObject = new JsonObject();
            for (Map.Entry<String, Object> entry : src.valueSet()) {
                Object value = entry.getValue();
                if (value instanceof Integer) {
                    jsonObject.addProperty(entry.getKey(), (Integer) value);
                } else if (value instanceof Long) {
                    jsonObject.addProperty(entry.getKey(), (Long) value);
                } else if (value instanceof Double) {
                    jsonObject.addProperty(entry.getKey(), (Double) value);
                } else if (value instanceof String) {
                    jsonObject.addProperty(entry.getKey(), (String) value);
                } else if (value instanceof byte[]) {
                    String base64Blob = context.serialize(value).getAsString();
                    jsonObject.addProperty(entry.getKey(), base64Blob);
                }
            }
            return jsonObject;
        }

        @Override
        public ContentValues deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            ContentValues contentValues = new ContentValues();
            JsonObject jsonObject = json.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                JsonElement jsonElement = entry.getValue();
                if (jsonElement.isJsonPrimitive()) {
                    JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
                    if (jsonPrimitive.isNumber()) {
                        if (jsonPrimitive.getAsString().contains(".")) {
                            contentValues.put(entry.getKey(), jsonPrimitive.getAsDouble());
                        } else {
                            contentValues.put(entry.getKey(), jsonPrimitive.getAsLong());
                        }
                    } else if (jsonPrimitive.isString()) {
                        contentValues.put(entry.getKey(), jsonPrimitive.getAsString());
                    }
                } else if (jsonElement.isJsonArray()) {
                    byte[] blob = context.deserialize(jsonElement, byte[].class);
                    contentValues.put(entry.getKey(), blob);
                }
            }
            return contentValues;
        }
    }

    private static final String DATABASE_NAME = "super_config.db";
    private static final int DATABASE_OLD_VERSION_1 = 1;
    private static final int DATABASE_OLD_VERSION_2 = 2;
    private static final int DATABASE_VERSION = 11;
    private SQLiteDatabase writableDataBase;
    private SQLiteDatabase readableDataBase;

    public SuperConfigDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        writableDataBase = getWritableDatabase();
        readableDataBase = getReadableDatabase();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createElementTable = "CREATE TABLE IF NOT EXISTS element (" +
                "_id INTEGER PRIMARY KEY, " +
                "element_id INTEGER," +
                "config_id INTEGER," +
                "element_type INTEGER," +
                "element_value TEXT," +
                "element_middle_value TEXT," +
                "element_up_value TEXT," +
                "element_down_value TEXT," +
                "element_left_value TEXT," +
                "element_right_value TEXT," +
                "element_layer INTEGER," +
                "element_mode INTEGER," +
                "element_turbo INTEGER," +
                "element_linear_trigger INTEGER," +
                "element_trigger_max INTEGER," +
                "element_trigger_ramp_time INTEGER," +
                "element_function INTEGER," +
                "element_sense INTEGER," +
                "element_central_x INTEGER," +
                "element_central_y INTEGER," +
                "element_width INTEGER," +
                "element_height INTEGER," +
                "element_area_width INTEGER," +
                "element_area_height INTEGER," +
                "element_text TEXT," +
                "element_click_text TEXT," +
                "element_background_icon TEXT," +
                "element_click_background_icon TEXT," +
                "element_radius INTEGER," +
                "element_opacity INTEGER," +
                "element_thick INTEGER," +
                "element_background_color INTEGER," +
                "element_color INTEGER," +
                "element_pressed_color INTEGER," +
                "element_child_position_follow INTEGER DEFAULT 1," +
                "element_child_other_follow INTEGER DEFAULT 0," +
                "element_create_time INTEGER" +
                ")";

        db.execSQL(createElementTable);

        String createConfigTable = "CREATE TABLE IF NOT EXISTS config (" +
                "_id INTEGER PRIMARY KEY, " +
                "config_id INTEGER," +
                "config_name TEXT," +
                "touch_enable TEXT," +
                "touch_mode TEXT," +
                "touch_sense INTEGER," +
                "game_vibrator TEXT," +
                "button_vibrator TEXT," +
                "config_order INTEGER," +
                "multi_touch TEXT," +
                "local_cursor TEXT" +
                ")";

        db.execSQL(createConfigTable);
    }
    public void deleteTable(String tableName){
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DROP TABLE IF EXISTS " + tableName);
    }

    private static boolean hasColumn(SQLiteDatabase db, String tableName, String columnName) {
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + tableName + ")", null)) {
            int nameIndex = cursor.getColumnIndex("name");
            if (nameIndex < 0) {
                return false;
            }
            while (cursor.moveToNext()) {
                if (columnName.equals(cursor.getString(nameIndex))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void addColumnIfMissing(SQLiteDatabase db, String tableName, String columnName, String definition) {
        if (!hasColumn(db, tableName, columnName)) {
            db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + definition + ";");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        System.out.println("SuperConfigDatabaseHelper.onUpgrade");
        if (oldVersion < 3){
            addColumnIfMissing(db, "config", "game_vibrator", "TEXT DEFAULT 'false'");
            addColumnIfMissing(db, "config", "button_vibrator", "TEXT DEFAULT 'false'");
        }
        if (oldVersion < 4){
            db.execSQL("ALTER TABLE config ADD COLUMN config_order INTEGER DEFAULT 0;");
            db.execSQL("UPDATE config SET config_order = config_id;");
        }
        if (oldVersion < 5){
            db.execSQL("ALTER TABLE config ADD COLUMN multi_touch TEXT DEFAULT 'false';");
        }
        if (oldVersion < 6){
            db.execSQL("ALTER TABLE config ADD COLUMN local_cursor TEXT DEFAULT 'false';");
        }
        if (oldVersion < 7){
            db.execSQL("ALTER TABLE element ADD COLUMN element_turbo INTEGER DEFAULT 0;");
        }
        if (oldVersion < 8){
            db.execSQL("ALTER TABLE element ADD COLUMN element_linear_trigger INTEGER DEFAULT 0;");
            db.execSQL("ALTER TABLE element ADD COLUMN element_trigger_max INTEGER DEFAULT 100;");
            db.execSQL("ALTER TABLE element ADD COLUMN element_trigger_ramp_time INTEGER DEFAULT 1000;");
        }
        if (oldVersion < 9){
            db.execSQL("ALTER TABLE element ADD COLUMN element_function INTEGER DEFAULT -1;");
        }
        if (oldVersion < 10){
            db.execSQL("ALTER TABLE element ADD COLUMN element_child_position_follow INTEGER DEFAULT 1;");
            db.execSQL("ALTER TABLE element ADD COLUMN element_child_other_follow INTEGER DEFAULT 0;");
        }
        if (oldVersion < 11){
            db.execSQL("UPDATE element SET element_thick = 15 WHERE element_thick > 15 AND element_type NOT IN (50, 69);");
        }
    }

    public void insertElement(ContentValues values){
        writableDataBase.insert("element",null,values);
    }

    public void deleteElement(long configId,long elementId){

        String selection = "config_id = ? AND element_id = ?";
        String[] selectionArgs = { String.valueOf(configId), String.valueOf(elementId) };

        writableDataBase.delete("element", selection, selectionArgs);
    }

    public void clearConfigElements(long configId){
        String selection = "config_id = ?";
        String[] selectionArgs = { String.valueOf(configId) };
        writableDataBase.delete("element", selection, selectionArgs);
    }

    public void updateElement(long configId,long elementId,ContentValues values){

        String selection = "config_id = ? AND element_id = ?";
        String[] selectionArgs = { String.valueOf(configId), String.valueOf(elementId) };

        writableDataBase.update(
                "element",
                values,
                selection,
                selectionArgs
        );
    }

    public List<Long> queryAllElementIds(long configId){

        String[] projection = { "element_id", "element_layer" };

        String selection = "config_id = ?";
        String[] selectionArgs = { String.valueOf(configId) };
        String orderBy = "element_id + (element_layer * 281474976710656) ASC";

        Cursor cursor = readableDataBase.query(
                "element",
                projection,
                selection,
                selectionArgs,
                null,
                null,
                orderBy
        );

        List<Long> elementIds = new ArrayList<>();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                int elementIdIndex = cursor.getColumnIndexOrThrow("element_id");
                long elementId = cursor.getLong(elementIdIndex);
                elementIds.add(elementId);
            }
            cursor.close();
        }
        System.out.println("elementIds = " + elementIds);
        return elementIds;
    }
    public Object queryElementAttribute(long configId,long elementId,String elementAttribute){

        String[] projection = { elementAttribute };

        String selection = "config_id = ? AND element_id = ?";
        String[] selectionArgs = { String.valueOf(configId), String.valueOf(elementId) };

        Cursor cursor = readableDataBase.query(
                "element",
                projection,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        Object o = null;
        if (cursor != null) {
            while (cursor.moveToNext()) {
                int columnIndex = cursor.getColumnIndexOrThrow(elementAttribute);
                switch (cursor.getType(columnIndex)) {
                    case Cursor.FIELD_TYPE_INTEGER:
                        o = cursor.getLong(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_FLOAT:
                        o = cursor.getDouble(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_STRING:
                        o = cursor.getString(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_BLOB:
                        o = cursor.getBlob(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_NULL:
                        break;
                }

            }
            cursor.close();
        }

        return o;
    }

    public Map<String, Object> queryAllElementAttributes(long configId,long elementId){
        Map<String, Object> resultMap = new HashMap<>();
        String selection = "config_id = ? AND element_id = ?";
        String[] selectionArgs = { String.valueOf(configId), String.valueOf(elementId) };

        Cursor cursor = readableDataBase.query(
                "element",
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );
        if (cursor.moveToFirst()) {
            int columnCount = cursor.getColumnCount();
            for (int i = 0; i < columnCount; i++) {
                String columnName = cursor.getColumnName(i);
                int columnType = cursor.getType(i);

                switch (columnType) {
                    case Cursor.FIELD_TYPE_INTEGER:
                        resultMap.put(columnName, cursor.getLong(i));
                        break;
                    case Cursor.FIELD_TYPE_STRING:
                        resultMap.put(columnName, cursor.getString(i));
                        break;
                    case Cursor.FIELD_TYPE_FLOAT:
                        resultMap.put(columnName, cursor.getDouble(i));
                        break;
                    case Cursor.FIELD_TYPE_BLOB:
                        resultMap.put(columnName, cursor.getBlob(i));
                        break;
                    case Cursor.FIELD_TYPE_NULL:
                        break;
                }
            }
        }
        cursor.close();
        return resultMap;
    }

    public void insertConfig(ContentValues values){
        if (!values.containsKey("config_order")) {
            long maxOrder = 0;
            Cursor cursor = readableDataBase.rawQuery("SELECT MAX(config_order) FROM config", null);
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    maxOrder = cursor.getLong(0);
                }
                cursor.close();
            }
            values.put("config_order", maxOrder + 1);
        }
        writableDataBase.insert("config",null,values);

    }

    public void deleteConfig(long configId){

        String selection = "config_id = ?";
        String[] selectionArgs = { String.valueOf(configId) };

        writableDataBase.delete("config", selection, selectionArgs);

        writableDataBase.delete("element", selection, selectionArgs);

    }

    public void updateConfig(long configId,ContentValues values){

        String selection = "config_id = ?";
        String[] selectionArgs = { String.valueOf(configId) };

        writableDataBase.update(
                "config",
                values,
                selection,
                selectionArgs
        );

    }

    public List<Long> queryAllConfigIds(){

        String[] projection = { "config_id" };
        String orderBy = "config_order ASC, config_id ASC";
        Cursor cursor = readableDataBase.query(
                "config",
                projection,
                null,
                null,
                null,
                null,
                orderBy
        );

        List<Long> configIds = new ArrayList<>();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                int configIdIndex = cursor.getColumnIndexOrThrow("config_id");
                long configId = cursor.getLong(configIdIndex);
                configIds.add(configId);
            }
            cursor.close();
        }

        System.out.println("configIds = " + configIds);
        return configIds;
    }

    public void reorderConfigs(List<Long> configIds) {
        for (int i = 0; i < configIds.size(); i++) {
            ContentValues values = new ContentValues();
            values.put("config_order", i);
            updateConfig(configIds.get(i), values);
        }
    }

    public Object queryConfigAttribute(long configId,String configAttribute,Object defaultValue){

        String[] projection = { configAttribute };

        String selection = "config_id = ?";
        String[] selectionArgs = { String.valueOf(configId) };

        Cursor cursor = readableDataBase.query(
                "config",
                projection,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        Object o = null;
        if (cursor != null) {
            while (cursor.moveToNext()) {
                int columnIndex = cursor.getColumnIndexOrThrow(configAttribute);
                switch (cursor.getType(columnIndex)) {
                    case Cursor.FIELD_TYPE_INTEGER:
                        o = cursor.getLong(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_FLOAT:
                        o = cursor.getDouble(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_STRING:
                        o = cursor.getString(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_BLOB:
                        o = cursor.getBlob(columnIndex);
                        break;
                    case Cursor.FIELD_TYPE_NULL:
                        break;
                }

            }
            cursor.close();
        }
        if (o == null){
            return defaultValue;
        }
        return o;
    }

    public String exportConfig(Long configId){
        List<ContentValues> elementsValueList = new ArrayList<>();
        ContentValues settingValues = new ContentValues();

        String selection = "config_id = ?";

        String[] selectionArgs = { String.valueOf(configId) };

        Cursor cursor = readableDataBase.query(
                "element",
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                ContentValues contentValues = new ContentValues();

                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    String columnName = cursor.getColumnName(i);
                    if (columnName.equals("_id")){
                        continue;
                    }
                    int type = cursor.getType(i);

                    switch (type) {
                        case Cursor.FIELD_TYPE_INTEGER:
                            contentValues.put(columnName, cursor.getLong(i));
                            break;
                        case Cursor.FIELD_TYPE_FLOAT:
                            contentValues.put(columnName, cursor.getDouble(i));
                            break;
                        case Cursor.FIELD_TYPE_STRING:
                            contentValues.put(columnName, cursor.getString(i));
                            break;
                        case Cursor.FIELD_TYPE_BLOB:
                            contentValues.put(columnName, cursor.getBlob(i));
                            break;
                        case Cursor.FIELD_TYPE_NULL:
                            break;
                    }
                }

                elementsValueList.add(contentValues);

            } while (cursor.moveToNext());
        }

        cursor = readableDataBase.query(
                "config",
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            for (int i = 0; i < cursor.getColumnCount(); i++) {
                String columnName = cursor.getColumnName(i);
                if (columnName.equals("_id")){
                    continue;
                }
                int type = cursor.getType(i);

                switch (type) {
                    case Cursor.FIELD_TYPE_INTEGER:
                        settingValues.put(columnName, cursor.getLong(i));
                        break;
                    case Cursor.FIELD_TYPE_FLOAT:
                        settingValues.put(columnName, cursor.getDouble(i));
                        break;
                    case Cursor.FIELD_TYPE_STRING:
                        settingValues.put(columnName, cursor.getString(i));
                        break;
                    case Cursor.FIELD_TYPE_BLOB:
                        settingValues.put(columnName, cursor.getBlob(i));
                        break;
                    case Cursor.FIELD_TYPE_NULL:
                        break;
                }
            }
        }

        cursor.close();

        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(ContentValues.class, new ContentValuesSerializer());
        gsonBuilder.disableHtmlEscaping();
        Gson gson = gsonBuilder.create();
        ContentValues[] elementsValues = elementsValueList.toArray(new ContentValues[0]);

        String settingsJson = gson.toJson(settingValues);

        StringBuilder elementLines = new StringBuilder();
        for (int i = 0; i < elementsValues.length; i++) {
            String elementJson = gson.toJson(elementsValues[i]);
            if (i > 0) {
                elementLines.append(",\n");
            }
            elementLines.append("    ").append(elementJson);
        }

        StringBuilder output = new StringBuilder();
        output.append("{\n");
        output.append("  \"settings\": ").append(settingsJson).append(",\n");
        if (elementsValues.length == 0) {
            output.append("  \"elements\": []\n");
        }
        else {
            output.append("  \"elements\": [\n");
            output.append(elementLines).append("\n");
            output.append("  ]\n");
        }
        output.append("}");
        return output.toString();
    }

    private ExportData parseExportData(String configString) {
        try {
            JsonElement rootElement = new JsonParser().parse(configString);
            if (!rootElement.isJsonObject()) {
                return null;
            }

            JsonObject root = rootElement.getAsJsonObject();
            if (!root.has("settings") || !root.has("elements")) {
                return null;
            }

            JsonElement settingsElement = root.get("settings");
            JsonElement elementsElement = root.get("elements");
            if (!settingsElement.isJsonObject() && !settingsElement.isJsonPrimitive()) {
                return null;
            }
            if (!elementsElement.isJsonArray() && !elementsElement.isJsonPrimitive()) {
                return null;
            }

            ExportData data = new ExportData();
            data.version = root.has("version") ? root.get("version").getAsInt() : -1;
            data.settings = settingsElement.isJsonPrimitive()
                    ? settingsElement.getAsString() : settingsElement.toString();
            data.elements = elementsElement.isJsonPrimitive()
                    ? elementsElement.getAsString() : elementsElement.toString();
            return data;
        }
        catch (Exception e) {
            return null;
        }
    }

    public int importConfig(String configString){
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(ContentValues.class, new ContentValuesSerializer());
        Gson gson = gsonBuilder.create();
        ExportData exportData = parseExportData(configString);
        if (exportData == null) {
            return -1;
        }
        int version = exportData.version;
        String settingString = exportData.settings;
        String elementsString = exportData.elements;

        if (version == DATABASE_OLD_VERSION_1){
            String regex = "(\"element_type\":)\\s*51";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(elementsString);
            if (matcher.find()) {
                elementsString = matcher.replaceAll("$13");
            }
        }
        ContentValues settingValues = gson.fromJson(settingString, ContentValues.class);
        ContentValues[] elements = gson.fromJson(elementsString, ContentValues[].class);

        Map<ContentValues,List<ContentValues>> groupButtonMaps = new HashMap<>();
        for (ContentValues groupButtonElement : elements){
            if ((long)groupButtonElement.get(Element.COLUMN_INT_ELEMENT_TYPE) == Element.ELEMENT_TYPE_GROUP_BUTTON){
                List<ContentValues> childElements = new ArrayList<>();

                String[] childElementStringIds = ((String) groupButtonElement.get(Element.COLUMN_STRING_ELEMENT_VALUE)).split(",");
                for (String childElementStringId : childElementStringIds){
                    long childElementId = Long.parseLong(childElementStringId);
                    for (ContentValues element : elements){
                        if ((long)element.get(Element.COLUMN_LONG_ELEMENT_ID) == childElementId){
                            childElements.add(element);
                            break;
                        }
                    }
                }
                groupButtonMaps.put(groupButtonElement,childElements);

            }
        }

        Long newConfigId = System.currentTimeMillis();
        settingValues.put(PageConfigController.COLUMN_LONG_CONFIG_ID,newConfigId);
        insertConfig(settingValues);

        long elementId = System.currentTimeMillis();
        for (ContentValues contentValues : elements){
            contentValues.put(Element.COLUMN_LONG_ELEMENT_ID,elementId ++);
            contentValues.put(Element.COLUMN_LONG_CONFIG_ID,newConfigId);
            insertElement(contentValues);
        }

        for (Map.Entry<ContentValues, List<ContentValues>> groupButtonMap : groupButtonMaps.entrySet()) {
            String newValue = "-1";
            for (ContentValues childElement : groupButtonMap.getValue()){
                newValue = newValue + "," + childElement.get(Element.COLUMN_LONG_ELEMENT_ID);
            }
            ContentValues groupButton = groupButtonMap.getKey();
            groupButton.put(Element.COLUMN_STRING_ELEMENT_VALUE,newValue);
            updateElement(  (Long) groupButton.get(Element.COLUMN_LONG_CONFIG_ID),
                    (Long) groupButton.get(Element.COLUMN_LONG_ELEMENT_ID),
                    groupButton);
        }

        return 0;
    }

    public int mergeConfig(String configString,Long existConfigId){
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(ContentValues.class, new ContentValuesSerializer());
        Gson gson = gsonBuilder.create();
        ExportData exportData = parseExportData(configString);
        if (exportData == null) {
            return -1;
        }
        int version = exportData.version;
        String settingString = exportData.settings;
        String elementsString = exportData.elements;

        if (version == DATABASE_OLD_VERSION_1){
            String regex = "(\"element_type\":)\\s*51";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(elementsString);
            if (matcher.find()) {
                elementsString = matcher.replaceAll("$13");
            }
        } else if (version == DATABASE_OLD_VERSION_2){

        }

        ContentValues[] elements = gson.fromJson(elementsString, ContentValues[].class);

        Map<ContentValues,List<ContentValues>> groupButtonMaps = new HashMap<>();
        for (ContentValues groupButtonElement : elements){
            if ((long)groupButtonElement.get(Element.COLUMN_INT_ELEMENT_TYPE) == Element.ELEMENT_TYPE_GROUP_BUTTON){
                List<ContentValues> childElements = new ArrayList<>();

                String[] childElementStringIds = ((String) groupButtonElement.get(Element.COLUMN_STRING_ELEMENT_VALUE)).split(",");
                for (String childElementStringId : childElementStringIds){
                    long childElementId = Long.parseLong(childElementStringId);
                    for (ContentValues element : elements){
                        if ((long)element.get(Element.COLUMN_LONG_ELEMENT_ID) == childElementId){
                            childElements.add(element);
                            break;
                        }
                    }
                }
                groupButtonMaps.put(groupButtonElement,childElements);

            }
        }

        long elementId = System.currentTimeMillis();
        for (ContentValues contentValues : elements){
            contentValues.put(Element.COLUMN_LONG_ELEMENT_ID,elementId ++);
            contentValues.put(Element.COLUMN_LONG_CONFIG_ID,existConfigId);
            insertElement(contentValues);
        }

        for (Map.Entry<ContentValues, List<ContentValues>> groupButtonMap : groupButtonMaps.entrySet()) {
            String newValue = "-1";
            for (ContentValues childElement : groupButtonMap.getValue()){
                newValue = newValue + "," + childElement.get(Element.COLUMN_LONG_ELEMENT_ID);
            }
            ContentValues groupButton = groupButtonMap.getKey();
            groupButton.put(Element.COLUMN_STRING_ELEMENT_VALUE,newValue);
            updateElement(  (Long) groupButton.get(Element.COLUMN_LONG_CONFIG_ID),
                            (Long) groupButton.get(Element.COLUMN_LONG_ELEMENT_ID),
                            groupButton);
        }

        return 0;
    }

}

