# Visual HUD (Fabric, Minecraft 1.21.11)

Таргет худ (ник, HP, броня, предмет в руке), прочность своей брони слева, аура на 1.5 сек при ударе по игроку.

## Сборка через GitHub (ничего не ставить)
1. Создай аккаунт на github.com и новый репозиторий.
2. Распакуй архив. Загрузи СОДЕРЖИМОЕ папки visualhud (Add file -> Upload files), перетащив файлы и папку src.
3. Папка .github скрытая и может не загрузиться. Тогда: Add file -> Create new file,
   имя `.github/workflows/build.yml`, вставь туда текст из этого файла и нажми Commit.
4. Вкладка Actions -> последний запуск build -> внизу Artifacts -> visualhud-jar.

## Сборка на компьютере
Нужны JDK 21 и Gradle 9.2. В папке проекта: `gradle build`. Результат в build/libs/.

## Установка
В папку mods положи visualhud-1.0.0.jar и Fabric API для 1.21.11. Нужен Fabric Loader 0.18.1 или новее.

## Настройка
Цвета и длительности — в начале файла VisualHud.java.
