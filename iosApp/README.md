# Запуск iOS

Нужны macOS, полный Xcode с iOS Simulator и JDK 21. Command Line Tools без Xcode недостаточно. CocoaPods не используется: Xcode напрямую вызывает Gradle и подключает статический framework `Shared`.

1. Проверьте `xcode-select -p`: путь должен указывать внутрь установленного Xcode.
2. Откройте `WorkoutJournal.xcodeproj`, выберите схему **WorkoutJournal** и симулятор iPhone с iOS 16 или новее.
3. Нажмите **Run**. Фаза **Compile Kotlin Framework** собирает общий код перед компиляцией Swift.

При запуске из терминала:

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
xcodebuild -project iosApp/WorkoutJournal.xcodeproj \
  -scheme WorkoutJournal -configuration Debug \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath iosApp/DerivedData CODE_SIGNING_ALLOWED=NO build
```

Команда выполняется из корня репозитория. При локально скачанном JDK задайте `JAVA_HOME` его абсолютным путём. Для симулятора аккаунт разработчика не нужен. Для физического iPhone задайте собственный **Team** в **Signing & Capabilities** и уникальный bundle identifier при необходимости.

У приложения нет сетевых разрешений и сервера. Локальная база создаётся общим Kotlin-кодом. Очистка данных/удаление приложения удаляет журнал; импорт и экспорт не реализованы.

На машине без полного Xcode можно проверить XML/plist и общий Kotlin-код, но это не доказывает успешную сборку iOS.
