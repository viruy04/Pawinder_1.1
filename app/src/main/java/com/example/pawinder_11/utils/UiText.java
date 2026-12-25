package com.example.pawinder_11.utils;

import android.content.Context;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Единая точка перевода интерфейса RU ⇄ EN. Все статические строки приложения (в разметке и в коде)
 * проходят через {@link #t(Context, String)}; дерево View переводится целиком через {@link
 * #apply(Context, View)}. Данные с сервера (описания, клички) переводятся отдельно через {@link
 * TranslationManager}.
 */
public final class UiText {

    private static final Map<String, String> RU_TO_EN = new HashMap<>();
    private static final Map<String, String> EN_TO_RU = new HashMap<>();
    private static final Map<String, String> RU_TO_EN_LOWER = new HashMap<>();
    private static final Map<String, String> EN_TO_RU_LOWER = new HashMap<>();

    private static final Pattern MAX_LEN = Pattern.compile("^Не больше (\\d+) символов$");
    private static final Pattern MAX_LEN_EN = Pattern.compile("^No more than (\\d+) characters$");
    private static final Pattern MIN_LEN = Pattern.compile("^Минимум (\\d+) символов$");
    private static final Pattern MIN_LEN_EN = Pattern.compile("^At least (\\d+) characters$");

    private static void add(String ru, String en) {
        RU_TO_EN.put(ru, en);
        EN_TO_RU.putIfAbsent(en, ru);
        RU_TO_EN_LOWER.put(ru.toLowerCase(Locale.ROOT), en);
        EN_TO_RU_LOWER.putIfAbsent(en.toLowerCase(Locale.ROOT), ru);
    }

    /** Только RU → EN (английское слово встречается в интерфейсе и по-русски, напр. «Email»). */
    private static void addOneWay(String ru, String en) {
        RU_TO_EN.put(ru, en);
        RU_TO_EN_LOWER.put(ru.toLowerCase(Locale.ROOT), en);
    }

    static {
        // --- Нижняя навигация ---
        add("Лента", "Feed");
        add("Свайпы", "Swipes");
        add("Избранное", "Favorites");

        // --- Профиль ---
        add("Профиль", "Profile");
        add("ЛИЧНЫЕ ДАННЫЕ", "PERSONAL DATA");
        add("Местоположение", "Location");
        add("Изменить", "Edit");
        add("Выйти", "Log out");
        add("▮ Избранные питомцы", "▮ Favorite pets");
        add("Аватар пользователя", "User avatar");
        add("Изменить аватар", "Change avatar");
        add("Загрузка…", "Loading…");
        add("Загрузка", "Loading");
        add("Не указано", "Not specified");
        add("Не указана", "Not specified");
        add("Не указан", "Not specified");
        add("Не удалось загрузить", "Failed to load");
        add("Профиль ещё загружается", "Profile is still loading");
        add("Редактировать профиль", "Edit profile");
        add("Сохранить", "Save");
        add("Отмена", "Cancel");
        add("Имя", "First name");
        add("Фамилия", "Last name");
        add("Страна", "Country");
        add("Город", "City");
        add("— страна не выбрана —", "— no country selected —");
        add("— город не выбран —", "— no city selected —");
        add("Пожалуйста, выберите город", "Please select a city");
        add("Выберите аватар", "Choose an avatar");
        add("Язык", "Language");
        add("Не удалось загрузить города", "Failed to load cities");
        add("Не удалось загрузить страны", "Failed to load countries");
        add("Проверьте введённые данные", "Please check the entered data");
        add(
                "Пока ничего нет. Свайпните вправо, чтобы добавить питомца.",
                "Nothing here yet. Swipe right to add a pet.");
        add("Удалить из избранного", "Remove from favorites");
        add("Адрес", "Address");

        // --- Ошибки / сообщения ---
        add("Нет связи с сервером", "No connection to the server");
        add(
                "Нет связи с сервером, питомец не добавлен в избранное",
                "No connection to the server, the pet was not added to favorites");
        add(
                "Нет связи с сервером. Проверь подключение к интернету.",
                "No connection to the server. Check your internet connection.");
        add("Список питомцев пуст", "The pet list is empty");
        add("Повторить", "Retry");
        add("Не удалось загрузить питомцев", "Failed to load pets");
        add("Не удалось загрузить избранное", "Failed to load favorites");
        add("Не удалось загрузить профиль", "Failed to load profile");
        add("Не удалось удалить", "Failed to remove");
        add("Не удалось добавить в избранное", "Failed to add to favorites");
        add("Ошибка сервера", "Server error");
        add("Ошибка сети", "Network error");
        add("Не удалось загрузить ленту (HTTP 500)", "Failed to load the feed (HTTP 500)");
        add("Ошибка сети: тестовый сетевой сбой", "Network error: test network failure");
        add("Не удалось обработать данные ленты", "Failed to process feed data");
        add("Не удалось загрузить карточку. Код", "Failed to load the card. Code");
        add("Не удалось определить питомца.", "Could not identify the pet.");

        // --- Свайпы ---
        add("Фильтры", "Filters");
        add("Умный подбор: выкл.", "Smart match: off");
        add("Умный подбор: вкл.", "Smart match: on");
        add("Умный подбор", "Smart match");
        add("Нет питомцев по выбранным фильтрам", "No pets match the selected filters");
        add(
                "Питомцы закончились или не подходят под фильтры.",
                "No more pets, or none match the filters.");
        add("Показать пропущенных снова", "Show skipped pets again");
        add("Имя питомца", "Pet name");
        add("Информация о питомце", "Pet info");
        add("Фильтры питомцев", "Pet filters");
        add("Вид животного", "Animal type");
        add("Пол", "Sex");
        add("Возраст", "Age");
        add("Порода", "Breed");
        add("Активность", "Activity");
        add("Применить", "Apply");
        add("Сбросить", "Reset");
        add("Закрыть", "Close");
        add("Любой", "Any");
        add("Любая", "Any");
        add("Кошки", "Cats");
        add("Собаки", "Dogs");
        add("Мальчик", "Boy");
        add("Девочка", "Girl");
        add("До 1 года", "Under 1 year");
        add("1–3 года", "1–3 years");
        add("4–7 лет", "4–7 years");
        add("8 лет и старше", "8 years and older");
        add("Низкая", "Low");
        add("Умеренная", "Moderate");
        add("Высокая", "High");
        add("Использовать умный подбор", "Use smart match");
        add(
                "Подбор постепенно учитывает питомцев, которых вы лайкаете: вид, породу, размер собаки, активность и возраст. Прогресс сохраняется отдельно от фильтров и не пропадает при выключении режима.",
                "Matching gradually learns from the pets you like: type, breed, dog size, activity and age. Progress is stored separately from filters and is kept when the mode is turned off.");
        add("Сбросить прогресс", "Reset progress");
        add("Сбросить обучение?", "Reset learning?");
        add(
                "История лайков для умного подбора будет очищена. Сам режим и установленные фильтры останутся без изменений.",
                "The like history used for smart match will be cleared. The mode itself and your filters stay unchanged.");
        add("Прогресс умного подбора сброшен", "Smart match progress has been reset");

        // --- Карточка питомца ---
        add("Фотография питомца", "Pet photo");
        add("Назад", "Back");
        add("Кошка", "Cat");
        add("Собака", "Dog");
        add("Питомец", "Pet");
        add("О питомце", "About the pet");
        add("Описание", "Description");
        add("Привычки", "Habits");
        add("Привычки питомца", "Pet habits");
        add("Характер", "Character");
        add("Темперамент", "Temperament");
        add("Уровень активности", "Activity level");
        add("Дата рождения", "Date of birth");
        add("Без имени", "Unnamed");
        add("Порода не указана", "Breed not specified");
        add("Описание пока не добавлено.", "No description added yet.");
        add("Привычки пока не указаны.", "No habits specified yet.");
        add("Возраст не указан", "Age not specified");
        add("Дата рождения указана некорректно", "Date of birth is invalid");
        add("Возраст не удалось определить", "Could not determine the age");
        add("Меньше месяца", "Less than a month");

        // --- Вход / регистрация ---
        add("Вход", "Sign in");
        add("Логин", "Login");
        add("Пароль", "Password");
        add("Войти", "Log in");
        add("Ещё нет аккаунта?", "Don't have an account yet?");
        add("Регистрация", "Sign up");
        addOneWay("Почта", "Email");
        add("Повторите пароль", "Repeat password");
        add("Показать или скрыть пароль", "Show or hide password");
        add("Показать или скрыть повтор пароля", "Show or hide repeated password");
        add("Зарегистрироваться", "Create account");
        add("Создаём профиль…", "Creating profile…");
        add("Введите логин", "Enter your login");
        add("Введите пароль", "Enter your password");
        add("Введите корректную почту", "Enter a valid email");
        add("Пароли не совпадают", "Passwords do not match");
        add("Неверный логин или пароль", "Wrong login or password");
        add("Логотип Pawinder", "Pawinder logo");
        add("Логин или почта уже заняты", "Login or email is already taken");
        add("Требования к паролю:", "Password requirements:");
        add("От 8 до 45 символов", "8 to 45 characters");
        add("Изменить фильтры", "Change filters");
        add("Вы просмотрели все подходящие карточки", "You have viewed all matching pets");
        add(
                "Имя: от 1 до 45 букв. Между буквами допустимы пробел, дефис и апостроф.",
                "Name: 1 to 45 characters. Use letters and internal spaces, hyphens or apostrophes.");
        add("Контакты приюта", "Shelter contact");
        add("Адрес", "Address");
        add("Перевод…", "Translating…");
        add("Перевод недоступен. Оригинал:", "Translation unavailable. Original:");
        add("Контакты не указаны", "No contact information provided");
        add("Пропустить питомца", "Skip pet");
        add("Добавить питомца в избранное", "Add pet to favorites");
        add("Заглавная буква", "Uppercase letter");
        add("Цифра", "Digit");
        add("Спецсимвол (!@#...)", "Special character (!@#...)");
        add("Без пробелов", "No spaces");
        add("Начинается с буквы или цифры", "Starts with letter or digit");
        add("Пароль не соответствует всем требованиям", "Password does not meet all requirements");
    }

    private UiText() {}

    public static boolean isEnglish(Context context) {
        return "en".equalsIgnoreCase(LanguageManager.getLanguage(context));
    }

    /** Переводит статическую строку интерфейса в выбранный язык. */
    public static String t(Context context, String text) {
        if (text == null || text.isEmpty()) return text;
        return translate(text, isEnglish(context));
    }

    /** Точное совпадение со словарём без учёта регистра (для данных с сервера). null — нет. */
    public static String lookup(Context context, String text) {
        if (text == null) return null;
        String key = text.trim().toLowerCase(Locale.ROOT);
        String result = isEnglish(context) ? RU_TO_EN_LOWER.get(key) : EN_TO_RU_LOWER.get(key);
        return result;
    }

    private static String translate(String text, boolean english) {
        Map<String, String> map = english ? RU_TO_EN : EN_TO_RU;
        String exact = map.get(text);
        if (exact != null) return exact;

        Matcher m = (english ? MAX_LEN : MAX_LEN_EN).matcher(text);
        if (m.matches()) {
            return english
                    ? "No more than " + m.group(1) + " characters"
                    : "Не больше " + m.group(1) + " символов";
        }
        m = (english ? MIN_LEN : MIN_LEN_EN).matcher(text);
        if (m.matches()) {
            return english
                    ? "At least " + m.group(1) + " characters"
                    : "Минимум " + m.group(1) + " символов";
        }

        // «Сообщение: 500» — переводим только часть до двоеточия
        int colon = text.indexOf(": ");
        if (colon > 0) {
            String head = map.get(text.substring(0, colon));
            if (head != null) return head + text.substring(colon);
        }
        return text;
    }

    /** Рекурсивно переводит все подписи, подсказки и описания в дереве View. */
    public static void apply(Context context, View root) {
        if (root == null) return;
        boolean english = isEnglish(context);
        applyRecursive(root, english);
    }

    private static void applyRecursive(View view, boolean english) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            if (!(view instanceof EditText)) {
                CharSequence text = tv.getText();
                if (text != null && text.length() > 0) {
                    String out = translate(text.toString(), english);
                    if (!out.contentEquals(text)) tv.setText(out);
                }
            }
            CharSequence hint = tv.getHint();
            if (hint != null && hint.length() > 0) {
                String out = translate(hint.toString(), english);
                if (!out.contentEquals(hint)) tv.setHint(out);
            }
        }
        CharSequence desc = view.getContentDescription();
        if (desc != null && desc.length() > 0) {
            String out = translate(desc.toString(), english);
            if (!out.contentEquals(desc)) view.setContentDescription(out);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyRecursive(group.getChildAt(i), english);
            }
        }
    }

    /** Переводит заголовки пунктов меню (нижняя навигация). */
    public static void applyMenu(Context context, Menu menu) {
        if (menu == null) return;
        boolean english = isEnglish(context);
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            CharSequence title = item.getTitle();
            if (title != null) item.setTitle(translate(title.toString(), english));
        }
    }
}
