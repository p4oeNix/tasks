import re, sys, html
CUT = " ✂ Кандидат на удаление."
H = {
# main
"preferences_look_and_feel": "Тема, цвет, значок приложения, язык и то, какой список открывается при запуске.",
"notifications": "Всё про напоминания: звук, вибрация, тихие часы, откладывание.",
"task_defaults": "С какими значениями создаётся новая задача: список, срок, напоминание, повтор.",
"task_list_options": "Как выглядит список задач: шрифт, отступы, что показывать на карточке задачи.",
"EPr_edit_screen_options": "Как выглядит экран создания и правки задачи: какие поля на нём есть и в каком порядке.",
"date_and_time": "Формат дат и время для быстрых кнопок «утро / день / вечер / ночь».",
"navigation_drawer": "Что показывать в боковом меню со списками.",
"backup_BPr_header": "Резервные копии задач: куда сохранять, сделать сейчас, восстановить из файла.",
"widget_settings": "Виджеты и ярлыки на рабочий стол телефона.",
"preferences_advanced": "Редкие технические настройки и полный сброс данных.",
# look and feel
"theme": "Светлая, тёмная или чёрная тема, либо как в системе.",
"theme_dynamic": "Цвета приложения подстраиваются под обои телефона.",
"color": "Основной цвет приложения: шапка, кнопки, выделение.",
"launcher_icon": "Цвет значка приложения на рабочем столе.",
"markdown": "Разметка текста значками: **жирный**, *курсив*, списки через дефис. Работает в названии и описании задачи." + CUT,
"open_last_viewed_list": "При запуске открывать тот список, который ты смотрел последним.",
"widget_open_list": "Какой список открывать при запуске, если настройка выше выключена.",
"language": "Язык интерфейса приложения.",
"translations": "Ссылка на сайт, где добровольцы переводят Tasks.org." + CUT,
# notifications
"troubleshooting": "Ссылка на справку Tasks.org на случай, если напоминания не приходят." + CUT,
"disable_battery_optimizations": "Открывает системную настройку, чтобы Android не усыплял приложение. Если этого не сделать, напоминания могут опаздывать.",
"completion_sound": "Короткий звук, когда отмечаешь задачу выполненной.",
"wearable_notifications": "Показывать напоминания на умных часах." + CUT,
"bundle_notifications": "Несколько напоминаний собираются в шторке в одну группу, а не висят по отдельности.",
"EPr_voiceRemindersEnabled_title": "Название задачи произносится голосом синтезатора речи. То же, что Voice в SplenDO.",
"more_settings": "Открывает системные настройки уведомлений этого приложения: мелодия, вибрация, показ на экране блокировки.",
"add_default_reminders": "Автоматически добавлять напоминание по умолчанию задачам, у которых есть срок, но нет напоминания.",
"rmd_EPr_rmd_time_title": "Во сколько напоминать о задаче, если у неё указана дата без времени.",
"persistent_notifications_setup": "Напоминание нельзя смахнуть из шторки, пока не выполнишь или не отложишь задачу.",
"swipe_to_snooze_description": "На сколько откладывается напоминание, если смахнуть его в шторке.",
"rmd_EPr_quiet_hours_start_title": "С какого времени напоминания приходят без звука и вибрации.",
"rmd_EPr_quiet_hours_end_title": "До какого времени длится тихий режим.",
"enabled": "Включает или выключает функцию из заголовка этого блока.",
# task defaults
"google_tasks_add_to_top": "Новая задача встаёт в начало списка, а не в конец.",
"default_list": "В какой список попадает новая задача, если список не выбран вручную.",
"default_tags": "Какие теги ставятся новой задаче автоматически." + CUT,
"EPr_default_importance_title": "Какой приоритет у новой задачи." + CUT,
"default_start_date": "Дата начала по умолчанию: до неё задача скрыта из списка." + CUT,
"default_due_date": "Срок, который ставится новой задаче сам: нет, сегодня, завтра и так далее.",
"default_calendar": "В какой календарь телефона добавлять событие для новой задачи." + CUT,
"EPr_default_reminders_title": "Когда напоминать по умолчанию: в момент срока, при просрочке или оба варианта.",
"EPr_default_reminders_mode_title": "Как звонит напоминание: один раз, пять раз подряд или без остановки, пока не отреагируешь.",
"default_recurrence": "Повтор, который ставится новой задаче сам: нет, каждый день, неделю и так далее.",
"repeats_from": "От чего отсчитывать следующий повтор: от срока задачи или от момента, когда ты её выполнил.",
"default_location": "Место, которое привязывается к новой задаче." + CUT,
"EPr_default_location_reminder_title": "Напоминать при приходе в место или при уходе из него." + CUT,
"location_update_interval_title": "Как часто приложение проверяет местоположение в фоне для напоминаний по месту." + CUT,
# task list
"font_size": "Размер текста в списке задач.",
"row_spacing": "Расстояние между задачами в списке.",
"EPr_fullTask_title": "Показывать длинное название целиком в несколько строк, а не обрезать до одной.",
"show_description": "Показывать под названием начало описания задачи.",
"show_full_description": "Показывать описание целиком, а не первые строки.",
"linkify": "Делать ссылки, телефоны и адреса почты в тексте нажимаемыми.",
"per_list_sort_title": "У каждого списка своя сортировка, а не одна общая на всё приложение.",
"chip_appearance": "Как выглядят метки на карточке задачи: текст со значком, только текст или только значок.",
"subtasks": "Показывать на карточке метку с числом подзадач." + CUT,
"start_date": "Показывать на карточке метку с датой начала." + CUT,
"places": "Показывать на карточке метку с местом." + CUT,
"lists": "Показывать на карточке метку с названием списка, как в углу карточки в SplenDO.",
"tags": "Показывать на карточке метки тегов." + CUT,
# task edit
"customize_edit_screen": "Какие поля есть на экране задачи и в каком порядке: срок, повтор, список, описание и остальные. Здесь можно спрятать ненужные.",
"back_button_saves_task": "Кнопка «Назад» сохраняет изменения. Если выключить, она их отменяет.",
"multiline_title": "Enter в названии задачи переносит строку, а не сохраняет задачу.",
"EPr_show_task_edit_comments": "Показывать блок комментариев внизу экрана задачи." + CUT,
"show_edit_screen_without_unlock": "Открывать задачу из уведомления прямо поверх экрана блокировки, без разблокировки телефона.",
# date and time
"always_display_full_date": "Писать дату полностью, например «29 декабря», а не «завтра».",
"date_shortcut_morning": "Какое время означает кнопка «Утро» при выборе срока.",
"date_shortcut_afternoon": "Какое время означает кнопка «День» при выборе срока.",
"date_shortcut_evening": "Какое время означает кнопка «Вечер» при выборе срока.",
"date_shortcut_night": "Какое время означает кнопка «Ночь» при выборе срока.",
"auto_dismiss_datetime_list": "В списке задач окно выбора даты закрывается сразу после выбора, без кнопки «ОК».",
"auto_dismiss_datetime_edit": "На экране задачи окно выбора даты закрывается сразу после выбора, без кнопки «ОК».",
"auto_dismiss_datetime_widget": "В виджете окно выбора даты закрывается сразу после выбора, без кнопки «ОК».",
# drawer
"customize_drawer": "Порядок и видимость пунктов бокового меню.",
"today": "Показывать в меню отдельный пункт «Сегодня» с задачами на сегодня.",
"filter_recently_modified": "Показывать в меню пункт с недавно изменёнными задачами." + CUT,
"hide_unused_tags": "Не показывать в меню теги, в которых нет задач." + CUT,
"hide_unused_places": "Не показывать в меню места, в которых нет задач." + CUT,
# backups
"documentation": "Ссылка на справку Tasks.org по этому разделу." + CUT,
"backup_directory": "Папка в телефоне, куда складываются файлы резервных копий.",
"backup_BAc_export": "Сразу сохранить все задачи в файл копии.",
"backup_BAc_import": "Загрузить задачи из файла копии. Этой кнопкой будем переносить твои задачи из SplenDO.",
"automatic_backups": "Приложение само сохраняет копию задач каждый день.",
"account": "Аккаунт Google, на Диск которого загружаются копии.",
"device_settings": "Системное резервное копирование Android: копия уезжает в Google вместе с данными телефона.",
"backups_ignore_warnings": "Не показывать предупреждение, что копии давно не делались.",
# widgets
"add_shortcut_to_home_screen": "Значок на рабочем столе, который сразу открывает создание задачи или нужный список.",
"add_widget_to_home_screen": "Виджет со списком задач на рабочем столе.",
# advanced
"astrid_sort_order": "Старый способ ручной сортировки перетаскиванием, оставшийся от предка приложения." + CUT,
"attachment_directory": "Папка, куда сохраняются файлы, прикреплённые к задачам." + CUT,
"EPr_cal_end_or_start_at_due_time": "Событие в календаре начинается или заканчивается в срок задачи." + CUT,
"EPr_manage_delete_completed_gcal": "Убрать из календаря события выполненных задач." + CUT,
"EPr_manage_delete_all_gcal": "Убрать из календаря все события, созданные задачами." + CUT,
"list": "Список, к которому относится настройка этого блока.",
"EPr_reset_preferences": "Вернуть все настройки к исходным. Задачи не удаляются.",
"reset_trusted_certificates": "Забыть сертификаты серверов синхронизации." + CUT,
"EPr_delete_task_data": "Удалить все задачи и списки без возможности вернуть. Осторожно.",
}
def load(p):
    try: s=open(p,encoding='utf8').read()
    except FileNotFoundError: return {}
    return dict(re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>',s,re.S))
def un(t):
    t=html.unescape(t.strip())
    if len(t)>1 and t[0]=='"' and t[-1]=='"': t=t[1:-1]
    return t.replace("\\'", "'").replace('\\"','"').replace("\\n","\n").replace("\\@","@").replace("\\?","?")
srcs=[load(p) for p in ('kmp/src/commonMain/composeResources/values/strings.xml','kmp/src/commonMain/composeResources/values-ru/strings.xml','app/src/main/res/values/strings.xml','app/src/main/res/values-ru/strings.xml')]
want=set(open('p4tools/keys.txt').read().split())
missing=want-set(H); print("no help for:",sorted(missing))
out={}
for k,v in H.items():
    titles={un(s[k]) for s in srcs if k in s}
    if not titles: print("no title for",k)
    for t in titles:
        if t in out and out[t]!=v: print("collision",repr(t),k)
        out.setdefault(t,v)
def q(s): return '"'+s.replace('\\','\\\\').replace('"','\\"').replace('$','\\$').replace('\n','\\n')+'"'
lines=["package org.tasks.compose.settings","","// p4 fork: explanations shown by the \"?\" button next to a setting.","// Generated by p4tools/gen_help.py, keyed by the row title as displayed (English and Russian).","internal val settingsHelp: Map<String, String> = mapOf("]
for t,v in sorted(out.items()): lines.append(f"    {q(t)} to {q(v)},")
lines.append(")"); lines.append("")
open('kmp/src/commonMain/kotlin/org/tasks/compose/settings/SettingsHelp.kt','w',encoding='utf8').write("\n".join(lines))
print(len(out),"entries")
