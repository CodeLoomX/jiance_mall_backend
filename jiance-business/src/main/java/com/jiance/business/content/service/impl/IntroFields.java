package com.jiance.business.content.service.impl;

import com.jiance.business.contact.ContactBook;
import java.util.*;
import java.util.regex.Pattern;
import com.jiance.common.exception.ServiceException;

/** 兼容旧 JSON，校验可编辑字段，原样保留未识别的扩展字段。 */
final class IntroFields
{
    private static final String DAYS = "一二三四五六日";
    private static final String CLOCK = "(?:[01][0-9]|2[0-3]):[0-5][0-9]";
    private static final Pattern OLD_HOURS = Pattern.compile(
        "周([一二三四五六日])(?:至|-|~)周?([一二三四五六日])\\s*(" + CLOCK + ")\\s*[-~至]\\s*(" + CLOCK + ")");
    private static final Set<String> COMPANY = Set.of("contactId","stockCode","website","hotline","wechat","qrcodeUrl",
        "address","mapPoint","summary","tags","logoUrl","serviceHours","images");
    private static final Set<String> ACADEMY = Set.of("awardTitle","supportLevel",
        "advantages","directions","overview","coverUrl","images");

    static void removeAcademyStats(Map<String, Object> data)
    {
        data.remove("plannedCourseCount");
        data.remove("storageQuotaGb");
        data.remove("storageQuotaGB");
    }

    static void readLegacy(Map<String, Object> data)
    {
        if (data.containsKey("serviceHours") || !(data.get("workHours") instanceof String original)) return;
        var match = OLD_HOURS.matcher(original.trim());
        if (!match.matches() || match.group(3).compareTo(match.group(4)) >= 0) return;
        int first = DAYS.indexOf(match.group(1)) + 1;
        int last = DAYS.indexOf(match.group(2)) + 1;
        if (first > last) return;
        List<Object> slots = new ArrayList<>();
        for (int day = first; day <= last; day++)
            slots.add(Map.of("day", day, "start", match.group(3), "end", match.group(4)));
        data.put("serviceHours", slots);
    }

    static Map<String, Object> merge(boolean company, Map<String, Object> existing, Map<String, Object> incoming)
    {
        Map<String, Object> data = new LinkedHashMap<>(existing);
        for (String key : company ? COMPANY : ACADEMY)
            if (incoming.containsKey(key)) data.put(key, incoming.get(key));
        for (Object item : list(data, "images", 12)) media(string(item, 500, "配图"));
        if (company)
        {
            media(text(data,"logoUrl",500));
            if (data.containsKey("contactId")) {
                data.keySet().removeAll(Set.of("hotline","dialNumber","wechat","qrcodeUrl","advisorName"));
            } else {
                String phone = text(data,"hotline",32);
                data.put("dialNumber",ContactBook.dialNumber(phone));
                media(text(data,"qrcodeUrl",500));
            }
            String website = text(data,"website",250);
            if (!website.isEmpty())
            {
                if (!website.matches("(?i)^(https?://)?([a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,63}(/[^\\s]*)?$"))
                    throw new ServiceException("请填写正确的官网域名");
                data.put("website",website.contains("://") ? website : "https://" + website);
            }
            if (!data.containsKey("contactId") && website.isEmpty() && text(data,"wechat",80).isEmpty()
                && text(data,"qrcodeUrl",500).isEmpty() && text(data,"hotline",32).isEmpty())
                throw new ServiceException("请至少填写一种联系方式");
            text(data,"stockCode",40);
            String address = text(data,"address",300);
            if (address.isEmpty() || (!incoming.containsKey("mapPoint") && !address.equals(existing.get("address"))))
                data.remove("mapPoint");
            else if (data.containsKey("mapPoint"))
                checkPoint(data);
            text(data,"summary",10000);
            for (Object item : list(data,"tags",30)) string(item,80,"业务标签");
            if (data.containsKey("serviceHours")) hours(data);
        }
        else
        {
            media(text(data,"coverUrl",500));
            text(data,"awardTitle",150);
            text(data,"supportLevel",200);
            text(data,"overview",10000);
            removeAcademyStats(data);
            for (Object item : list(data,"directions",30)) string(item,80,"赋能方向");
            for (Object item : list(data,"advantages",30))
            {
                if (item instanceof Map<?, ?> pair)
                {
                    if (pair.containsKey("title")) string(pair.get("title"),100,"优势标题");
                    string(pair.get("description"),500,"优势说明");
                }
                else string(item,500,"优势说明");
            }
        }
        return data;
    }

    private static void checkPoint(Map<String, Object> data)
    {
        String point = text(data,"mapPoint",48).replace('，', ',').replace(" ", "");
        if (point.isEmpty())
        {
            data.remove("mapPoint");
            return;
        }
        if (!point.matches("-?[0-9]{1,3}(?:\\.[0-9]+)?,-?[0-9]{1,2}(?:\\.[0-9]+)?"))
            throw new ServiceException("请按经度、纬度的顺序填写地图坐标，用逗号分隔");
        String[] parts = point.split(",");
        double longitude = Double.parseDouble(parts[0]), latitude = Double.parseDouble(parts[1]);
        if (Math.abs(longitude) > 180 || Math.abs(latitude) > 90 || (longitude == 0 && latitude == 0))
            throw new ServiceException("请检查地图坐标的经度和纬度");
        data.put("mapPoint",point);
    }

    private static void hours(Map<String, Object> data)
    {
        Map<Integer,SortedMap<String,String>> week = new TreeMap<>();
        for (Object item : list(data,"serviceHours",100))
        {
            if (!(item instanceof Map<?,?> slot) || !(slot.get("day") instanceof Integer day)
                || day < 1 || day > 7) throw new ServiceException("请正确选择接待星期");
            String start = string(slot.get("start"),5,"开始时间");
            String end = string(slot.get("end"),5,"结束时间");
            if (!start.matches(CLOCK) || !end.matches(CLOCK) || start.compareTo(end)>=0)
                throw new ServiceException("接待开始时间须早于结束时间");
            var periods = week.computeIfAbsent(day, ignored -> new TreeMap<>());
            for (var period : periods.entrySet())
                if (start.compareTo(period.getValue())<0 && period.getKey().compareTo(end)<0)
                    throw new ServiceException("周" + DAYS.charAt(day-1) + "接待时段重复或重叠");
            periods.put(start,end);
        }
        List<String> lines = new ArrayList<>();
        List<Map.Entry<Integer, String>> dayTexts = new ArrayList<>();
        week.forEach((day, periods) -> dayTexts.add(Map.entry(day,
            String.join("、", periods.entrySet().stream().map(p -> p.getKey() + "-" + p.getValue()).toList()))));
        int idx = 0;
        while (idx < dayTexts.size())
        {
            int startDay = dayTexts.get(idx).getKey();
            int endDay = startDay;
            String timeStr = dayTexts.get(idx).getValue();
            while (idx + 1 < dayTexts.size()
                && dayTexts.get(idx + 1).getKey() == endDay + 1
                && dayTexts.get(idx + 1).getValue().equals(timeStr))
            {
                idx++;
                endDay = dayTexts.get(idx).getKey();
            }
            String dayLabel = startDay == endDay
                ? "周" + DAYS.charAt(startDay - 1)
                : (endDay == startDay + 1
                    ? "周" + DAYS.charAt(startDay - 1) + "、周" + DAYS.charAt(endDay - 1)
                    : "周" + DAYS.charAt(startDay - 1) + "至周" + DAYS.charAt(endDay - 1));
            lines.add(dayLabel + " " + timeStr);
            idx++;
        }
        data.put("workHours", String.join("\n", lines));
    }

    private static List<?> list(Map<String,Object> data, String key, int max)
    {
        if (data.getOrDefault(key,List.of()) instanceof List<?> items && items.size() <= max) return items;
        throw new ServiceException(key + " 须为数组且不超过 " + max + " 项");
    }

    private static String string(Object value, int max, String key)
    {
        if (value instanceof String s && s.length() <= max) return s.trim();
        throw new ServiceException(key + " 须为文本且不超过 " + max + " 字");
    }

    private static String text(Map<String,Object> data, String key, int max)
    {
        String value = string(data.getOrDefault(key,""),max,key);
        data.put(key,value);
        return value;
    }

    private static void media(String url)
    {
        if (!url.isEmpty() && !url.matches("(?:https?://[^/\\s]+/|/profile/|/static/)[^\\s]+"))
            throw new ServiceException("请使用已上传图片或有效的图片 URL");
    }
}
