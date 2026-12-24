package com.example.pawinder_11.utils;

import android.content.Context;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;

public final class PetAge {
    private static final int PLURAL_TEEN_START = 10;
    private static final int PLURAL_TEEN_END = 20;
    private static final int PLURAL_FEW_START = 1;
    private static final int PLURAL_FEW_END = 5;
    private static final int PLURAL_ONE_ENDING = 1;
    private static final int LAST_TWO_DIGITS_BASE = 100;
    private static final int LAST_DIGIT_BASE = 10;

    private PetAge() {}

    public static String format(Context context, String birthdayValue) {
        if (birthdayValue == null || birthdayValue.trim().isEmpty()) {
            return UiText.t(context, "Возраст не указан");
        }
        try {
            LocalDate birthDate = LocalDate.parse(birthdayValue.trim());
            LocalDate today = LocalDate.now();
            if (birthDate.isAfter(today)) {
                return UiText.t(context, "Дата рождения указана некорректно");
            }

            Period agePeriod = Period.between(birthDate, today);
            int years = agePeriod.getYears();
            int months = agePeriod.getMonths();

            if (UiText.isEnglish(context)) {
                if (years == 0 && months == 0) return UiText.t(context, "Меньше месяца");
                if (years == 0) return months + (months == 1 ? " month" : " months");
                String y = years + (years == 1 ? " year" : " years");
                if (months == 0) return y;
                return y + " " + months + (months == 1 ? " month" : " months");
            }

            if (years == 0 && months == 0) return "Меньше месяца";
            if (years == 0) {
                return months + " " + plural(months, "месяц", "месяца", "месяцев");
            }
            if (months == 0) return years + " " + plural(years, "год", "года", "лет");
            return years
                    + " "
                    + plural(years, "год", "года", "лет")
                    + " "
                    + months
                    + " "
                    + plural(months, "месяц", "месяца", "месяцев");
        } catch (DateTimeParseException ex) {
            return UiText.t(context, "Возраст не удалось определить");
        }
    }

    private static String plural(int number, String one, String few, String many) {
        int n = Math.abs(number) % LAST_TWO_DIGITS_BASE;
        int n1 = n % LAST_DIGIT_BASE;
        if (n > PLURAL_TEEN_START && n < PLURAL_TEEN_END) return many;
        if (n1 > PLURAL_FEW_START && n1 < PLURAL_FEW_END) return few;
        if (n1 == PLURAL_ONE_ENDING) return one;
        return many;
    }
}
