package cn.local.nufeschedule;

import java.time.LocalDate;
import java.util.*;

final class ScheduleChanges {
    private static Map<String, Map<String, Set<Integer>>> schedules(Data data) {
        Map<String, Map<String, Set<Integer>>> result = new TreeMap<>();
        for (Data.Course c : data.courses) {
            String slot = String.format(Locale.ROOT, "周%c %02d:%02d–%02d:%02d",
                    "一二三四五六日".charAt(c.weekday - 1), c.startMinutes()/60,
                    c.startMinutes()%60, c.endMinutes()/60, c.endMinutes()%60);
            if (c.su > 0) slot += " 第" + c.su + "–" + c.eu + "节";
            String room = c.room.trim();
            if (!room.isEmpty()) slot += " · " + room;
            Set<String> teachers = new TreeSet<>();
            for (String teacher : c.teacher.split("、"))
                if (!teacher.trim().isEmpty()) teachers.add(teacher.trim());
            if (!teachers.isEmpty()) slot += " · " + String.join("、", teachers);
            result.computeIfAbsent(c.name, k -> new TreeMap<>())
                    .computeIfAbsent(slot, k -> new TreeSet<>()).addAll(c.weeks);
        }
        return result;
    }

    private static String weeks(Set<Integer> values) {
        List<String> ranges = new ArrayList<>();
        int first = 0, last = 0;
        for (int week : values) {
            if (first != 0 && week != last + 1) {
                ranges.add(first == last ? "" + first : first + "–" + last);
                first = 0;
            }
            if (first == 0) first = week;
            last = week;
        }
        ranges.add(first == last ? "" + first : first + "–" + last);
        return "第" + String.join("、", ranges) + "周";
    }

    private static void differences(List<String> lines, String prefix,
            Map<String, Set<Integer>> source, Map<String, Set<Integer>> other) {
        for (String slot : source.keySet()) {
            Set<Integer> affected = new TreeSet<>(source.get(slot));
            affected.removeAll(other.getOrDefault(slot, Collections.emptySet()));
            if (!affected.isEmpty()) lines.add(prefix + weeks(affected) + " " + slot);
        }
    }

    static String describe(Data old, Data fresh, LocalDate monday) {
        if (old.courses.isEmpty()) return "首次导入成功，共保存 " + fresh.courses.size() + " 条排课。";
        if (!old.semester.equals(fresh.semester))
            return "学期已从 " + old.semester + " 切换至 " + fresh.semester
                    + "，共保存 " + fresh.courses.size() + " 条排课。";
        Map<String, Map<String, Set<Integer>>> before = schedules(old), after = schedules(fresh);
        Set<String> names = new TreeSet<>(before.keySet());
        names.addAll(after.keySet());
        List<String> changes = new ArrayList<>();
        if (!monday.equals(old.monday))
            changes.add("第一周周一已调整为 " + monday + "，各周上课日期随之调整。");
        for (String name : names) {
            Map<String, Set<Integer>> a = before.getOrDefault(name, Collections.emptyMap());
            Map<String, Set<Integer>> b = after.getOrDefault(name, Collections.emptyMap());
            if (a.equals(b)) continue;
            List<String> lines = new ArrayList<>();
            lines.add((a.isEmpty() ? "新增" : b.isEmpty() ? "移除" : "调整") + "《" + name + "》");
            differences(lines, "原　", a, b);
            differences(lines, "现　", b, a);
            changes.add(String.join("\n", lines));
        }
        return changes.isEmpty() ? "已核对教务课表，课表没有变化。" : String.join("\n\n", changes);
    }
}