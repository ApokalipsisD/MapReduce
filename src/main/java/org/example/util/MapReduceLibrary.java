package org.example.util;

import org.example.task.KeyValue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MapReduceLibrary {

    private MapReduceLibrary() {}

    public static List<KeyValue> map(String content) {
        List<KeyValue> list = new ArrayList<>();

        Pattern pattern = Pattern.compile("\\p{L}+");
        Matcher matcher = pattern.matcher(content);

        while (matcher.find()) {
            String word = matcher.group().toLowerCase();
            list.add(new KeyValue(word, "1"));
        }

        return list;
    }

    public static String reduce(List<String> values) {
        return String.valueOf(values.size());
    }
}