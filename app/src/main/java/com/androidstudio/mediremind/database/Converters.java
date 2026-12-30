package com.androidstudio.mediremind.database;

import androidx.room.TypeConverter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Converters {

    @TypeConverter
    public static String fromList(List<String> list) {
        if (list == null) return "";
        return String.join(",", list);
    }

    @TypeConverter
    public static List<String> toList(String value) {
        if (value == null || value.isEmpty()) return new ArrayList<>();
        // Return a mutable list: Arrays.asList() is fixed-size and throws on add/remove.
        return new ArrayList<>(Arrays.asList(value.split(",")));
    }
}
