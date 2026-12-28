# Как писать KIF-тесты

[English](WRITING_TESTS.md) | Русский

Руководство для тех, кто пишет тесты. Установка и команды запуска описаны в [README](../README.md).
Приёмы из раздела 8 запускаются как настоящие тесты:
[`CookbookTest.kt`](../samples/kotlin/sample-shared/src/commonTest/kotlin/io/github/kifcmp/sample/login/CookbookTest.kt) и
[`CookbookTests.swift`](../samples/ios/KifSampleAppTests/CookbookTests.swift).

1. [Из чего состоит тест](#1-из-чего-состоит-тест)
2. [Идентификаторы](#2-идентификаторы)
3. [Как показать экран](#3-как-показать-экран)
4. [Все команды driver](#4-все-команды-driver)
5. [Ожидание](#5-ожидание)
6. [Подмена зависимостей](#6-подмена-зависимостей)
7. [Robot: общие шаги](#7-robot-общие-шаги)
8. [Готовые приёмы](#8-готовые-приёмы)
9. [Что и как проверять](#9-что-и-как-проверять)
10. [Если тест упал](#10-если-тест-упал)

## Основные понятия

**`driver` — это «пользователь» внутри теста.** Он делает то же, что человек с телефоном: находит элемент на экране,
нажимает, вводит текст и смотрит, что появилось. Тест командует, `driver` выполняет:

```kotlin
driver.tap(submit)                       // «нажми кнопку»
driver.assertTextEquals(error, "...")    // «посмотри, что там написано»
```

Создавать `driver` не нужно: он готов, как только экран показан. Внутри он разный (для Compose, Android View и iOS),
но команды везде одни и те же.

**Идентификатор — имя элемента**, по которому `driver` его находит. Например, `"login.submit"`.

**Заглушка — ненастоящий сервер или хранилище.** Отвечает то, что вы ей велели, поэтому тест не зависит от сети.

**Robot — ваш класс с готовыми шагами.** `driver` умеет мелкие действия: нажать, ввести. Robot складывает их в
понятный шаг: «войти с такой-то почтой и паролем». Он не обязателен, см. [раздел 7](#7-robot-общие-шаги).

| | Кто пишет | Что умеет | Пример |
| --- | --- | --- | --- |
| `driver` | уже есть во фреймворке | одно действие на любом экране | `driver.tap(submit)` |
| Robot | вы, для своего экрана | шаг из нескольких действий | `robot.signIn(email, password)` |

## 1. Из чего состоит тест

В каждом тесте четыре шага: **подменить** зависимости, **показать** экран, **сделать** действие,
**проверить** результат.

Kotlin (Compose Multiplatform и Android Compose):

```kotlin
class LoginScreenTest : KifTestCase() {
    @Test
    fun wrongPasswordShowsError() = runKifComposeTest {
        val fixture = LoginTestFixture()                          // 1. подменить: сеть и хранилище
        setContent { LoginScreen(fixture.dependencies) }          // 2. показать

        driver.typeText(LoginContract.email, "ann@example.test")  // 3. сделать
        driver.typeText(LoginContract.password, "wrong")
        driver.tap(LoginContract.submit)

        driver.assertTextEquals(LoginContract.error, "Wrong email or password")  // 4. проверить
    }
}
```

Swift (SwiftUI и UIKit):

```swift
import KIFCMPSwiftUI
@testable import MyApp
import XCTest

enum Ids {                                          // идентификаторы, см. раздел 2
    static let email = KifId(LoginIds.email)
    static let password = KifId(LoginIds.password)
    static let submit = KifId(LoginIds.submit)
    static let error = KifId(LoginIds.error)
}

final class LoginTests: KifTestCase {
    func testWrongPasswordShowsError() throws {
        let fixture = LoginFixture()                                        // 1. подменить
        try show(SwiftUILoginView(dependencies: fixture.dependencies))      // 2. показать

        try driver.typeText("ann@example.test", into: Ids.email)            // 3. сделать
        try driver.typeText("wrong", into: Ids.password)
        try driver.tap(Ids.submit)

        try driver.assertTextEquals(Ids.error, "Wrong email or password")   // 4. проверить
    }
}
```

`LoginTestFixture` и `LoginFixture` — обычные классы из `samples/`, в которых собраны заглушки.

## 2. Идентификаторы

Тест находит элемент по идентификатору. Если его нет, элемент нужно сначала пометить на экране.

| Экран | Как пометить |
| --- | --- |
| Compose | `Modifier.testTag(LoginContract.submit.value)` |
| Android View | `view.tag = LoginContract.submit.value` или `android:id="@+id/..."` |
| SwiftUI, UIKit | `.accessibilityIdentifier(...)` / `view.accessibilityIdentifier = ...` |

Идентификатор — это просто строка. Важно одно: на экране и в тесте она должна быть **одинаковой**. Где её
хранить, зависит от проекта.

| Проект | Где хранить идентификаторы |
| --- | --- |
| Только Swift | В Swift. Kotlin и Gradle не нужны |
| Только Android или Compose | В Kotlin |
| Kotlin Multiplatform, iOS и Android | В общем коде на Kotlin, [один список на двоих](#общий-список-для-ios-и-android) |

### Только Swift

```swift
// Код приложения: обычные строки, фреймворк здесь не нужен
enum LoginIds {
    static let submit = "login.submit"
}

Button("Sign in") { ... }
    .accessibilityIdentifier(LoginIds.submit)
```

```swift
// Код тестов
@testable import MyApp

try driver.tap(KifId(LoginIds.submit))
try driver.tap("login.submit")            // то же самое: можно передать и строку
```

### Kotlin

```kotlin
object LoginContract : KifScreenContract("login") {
    val submit = id("submit")        // "login.submit": имя экрана добавляется само
    val title = exactId("TITLE")     // "TITLE": строка берётся как есть
}
```

`KifScreenContract` тоже не обязателен: подойдут обычные константы, `KifId(Tags.SUBMIT)` или `KifId("login.submit")`.

### Общий список для iOS и Android

Идентификаторы на элементы ставят руками на обеих платформах, но сам список строк можно сделать общим. В проекте на
Kotlin Multiplatform держите его в общем коде как `const val`:

```kotlin
object LoginTags {
    const val SUBMIT = "login.submit"
}
```

Если этот код входит во фреймворк, который использует iOS-приложение, Swift видит тот же список:

```swift
import shared                                        // KMP-фреймворк вашего приложения

enum Ids {
    static let submit = KifId(LoginTags.shared.SUBMIT)
}
```

Если строку в Kotlin переименуют или удалят, Swift-тест не соберётся, поэтому списки не разойдутся.

### Правила

- Идентификатор **уникален** среди видимых элементов. Если таких элементов два, команда завершится ошибкой.
- Метку ставят **на сам элемент**: на кнопку, поле, переключатель, а не на контейнер вокруг него.
- Для строк списка идентификатор строят из id данных: `KifId("cameras.row.${camera.id}")`, а не из номера строки.
- Если экран размечен для Appium через `contentDescription`, менять его не нужно:
  `runKifComposeTest(idMatcher = KifComposeDriver.byTestTagOrContentDescription) { ... }`.

## 3. Как показать экран

| Что показать | Как |
| --- | --- |
| Compose, целиком или частью | `runKifComposeTest { setContent { Screen() } ... }` |
| Android Activity | `runKifViewTest<LoginActivity> { ... }` |
| SwiftUI | `try show(MyView())` |
| UIKit | `try show(MyViewController())` |
| iOS внутри `UINavigationController` | `try show(screen, embedInNavigationController: true)` |

- `setContent` и `show` вызывают один раз за тест.
- Класс теста: в общем коде и Swift наследуйте `KifTestCase`. В Android-тестах подойдёт и
  `@RunWith(AndroidJUnit4::class)`.
- Можно показать только часть экрана. Она будет выглядеть «голой», без отступов и фона родителя: это нормально.
- Чтобы проверить переходы, показывайте граф навигации, а следующий экран замените заглушкой с идентификатором.

## 4. Все команды driver

`driver` доступен внутри теста сразу после показа экрана. Команды в Kotlin и Swift одинаковые. В Swift перед
каждой нужен `try`.

### Действия

| Что делает | Kotlin | Swift |
| --- | --- | --- |
| Нажать | `tap(id)` | `tap(id)` |
| Ввести текст в поле | `typeText(id, "text")` | `typeText("text", into: id)` |
| Заменить весь текст | `replaceText(id, "text")` | `replaceText("text", in: id)` |
| Очистить поле | `clearText(id)` | `clearText(in: id)` |

Перед `typeText` нажимать на поле не нужно. Переключатель меняют через `tap`.

### Проверки

| Что проверяет | Kotlin | Swift |
| --- | --- | --- |
| Элемент виден | `assertVisible(id)` | `assertVisible(id)` |
| Элемента не видно | `assertNotVisible(id)` | `assertNotVisible(id)` |
| Текст совпадает | `assertTextEquals(id, "text")` | `assertTextEquals(id, "text")` |
| Текст содержит | `assertTextContains(id, "text")` | `assertTextContains(id, "text")` |
| Активен | `assertEnabled(id)` | `assertEnabled(id)` |
| Неактивен | `assertEnabled(id, enabled = false)` | `assertEnabled(id, false)` |
| Включён | `assertChecked(id)` | `assertChecked(id)` |
| Выключен | `assertChecked(id, checked = false)` | `assertChecked(id, false)` |
| Размер | `assertSize(id, width = 228f, height = 220f)` | `assertSize(id, width: 228, height: 220)` |
| Положение | `assertPosition(id, x = 16f, y = 120f)` | `assertPosition(id, x: 16, y: 120)` |
| Рамка | `frame(id)` | `frame(id)` |
| Появился не позже срока | `assertAppearsWithin(id, 2.seconds)` | `assertAppearsWithin(id, 2)` |
| Время появления | `measureAppearance(id)` | `measureAppearance(id)` |

Размер и положение задаются в пунктах iOS или dp Android. `assertAppearsWithin` падает, если элемент не появился до срока, и возвращает время появления. `measureAppearance` только измеряет это время.

### Ожидание

| Что ждёт | Kotlin | Swift |
| --- | --- | --- |
| Элемент появился | `waitForVisible(id, timeout = 10.seconds)` | `waitForVisible(id, timeout: 10)` |
| Элемент исчез | `waitForAbsent(id, timeout = 10.seconds)` | `waitForAbsent(id, timeout: 10)` |
| Любое условие | `waitUntil("saved") { store.saved }` | `waitUntil("saved") { store.saved }` |

`waitForVisible` и `assertVisible` делают одно и то же, но первой можно задать время ожидания.

### Только iOS

| Что делает | Swift |
| --- | --- |
| Вызвать именованное действие accessibility (свайп, меню) | `performAccessibilityAction(named: "Delete", on: id)` |
| Провести пальцем (на SwiftUI не проверено) | `drag(id, by: CGVector(dx: 0, dy: -200))` |
| Список видимых идентификаторов, для отладки | `print(driver.displayedIdentifiers())` |

### Только Compose

Чего нет в `driver`, есть в стандартном Compose UI test: он доступен как `composeTest`. Тесту нужен
`@OptIn(ExperimentalTestApi::class)`. Примеры в [разделе 8](#8-готовые-приёмы).

## 5. Ожидание

**Не добавляйте `sleep` и `delay`.** Каждая команда ждёт сама:

- действие ждёт, пока элемент появится;
- проверка повторяется, пока не выполнится;
- через 5 секунд тест падает с описанием, чего не дождался.

Изменить время:

```kotlin
runKifComposeTest(wait = KifWait(timeout = 10.seconds)) { ... }   // для всего теста
driver.waitForVisible(id, timeout = 10.seconds)                   // для одной команды
```

```swift
override var wait: KifWait { KifWait(timeout: 10) }               // для всего класса
try driver.waitForVisible(id, timeout: 10)                        // для одной команды
```

**Осторожно с `assertNotVisible`:** она выполняется сразу, если элемента *ещё* нет. Сначала дождитесь того, что
должно появиться, и только потом проверяйте, чего быть не должно:

```kotlin
driver.assertVisible(Ids.home)       // дождались результата
driver.assertNotVisible(Ids.error)   // теперь проверка что-то значит
```

Обычный `assertEquals` / `XCTAssertEqual` не ждёт. Если данные меняются не сразу, сначала вызовите `waitUntil`.

## 6. Подмена зависимостей

Тест не должен ходить на настоящий сервер. Выберите самый простой способ, который подходит экрану.

**Экран получает зависимости параметрами** — просто передайте заглушки:

```kotlin
setContent { LoginScreen(fixture.dependencies) }
```

**Зависимости берутся из Koin:**

```kotlin
runKifComposeTest(overrides = { koin(loginModule, module { single<Api> { FakeApi() } }) }) { ... }
```

Если Koin уже запущен приложением (Android-тесты в `androidApp`), используйте отдельный экземпляр, чтобы не
испортить общий: `KoinIsolatedContext(koinApplication { modules(...) }) { Screen() }` внутри `setContent`.

**Общий объект или настройка** — замените на время теста. Прежнее значение вернётся само, даже если тест упал:

```kotlin
runKifComposeTest(overrides = {
    replace("clock", get = { Services.clock }, set = { Services.clock = it }, value = KifTestClock())
}) { ... }
```

```swift
overrides.replace(\.isEnabled, on: settings, with: true)   // до вызова show(...)
try show(MyView())
```

### Готовые заглушки

| Для чего | Класс | Пример |
| --- | --- | --- |
| Сеть | `KifNetworkStub` | `stub.on("POST", "/api/login") { KifNetworkStub.Response(status = 401) }` |
| Хранилище | `KifInMemoryStore` | `store["token"]` |
| Время | `KifTestClock` | `clock.advanceBy(5.minutes)`, в Swift `clock.advance(by: 300)` |
| Навигация | `KifRecordingNavigator` | `navigator.record("home")`, затем `navigator.last` |

Путь в `on` — регулярное выражение, при совпадении побеждает маршрут, добавленный последним. На запрос без
маршрута придёт статус 599: в интернет он не уйдёт. Список запросов лежит в `stub.requests`.

Подключить сеть: в Ktor `HttpClient(stub.asMockEngine())`, в Swift `overrides.network(stub)` для
`URLSession.shared` или `URLSession(configuration: stub.sessionConfiguration())`.

## 7. Robot: общие шаги

Robot — обычный класс, который вы пишете для одного экрана. К настоящим роботам он отношения не имеет: так называют
приём, когда шаги пользователя собирают в одном месте.

**Без robot** каждый тест логина повторяет одни и те же строки:

```kotlin
driver.typeText(LoginContract.email, "ann@example.test")
driver.typeText(LoginContract.password, "wrong")
driver.tap(LoginContract.submit)
driver.assertTextEquals(LoginContract.error, "Wrong email or password")
```

**С robot** остаётся одна строка, и она читается как сценарий:

```kotlin
LoginRobot(driver).signIn("ann@example.test", "wrong").assertError("Wrong email or password")
```

Если экран изменится, например добавится галочка «Согласен», вы поправите один robot, а не все тесты.

Как его написать. `apply` в Kotlin и `return self` в Swift нужны, чтобы шаги можно было писать цепочкой:

```kotlin
class LoginRobot(driver: KifDriver) : KifRobot<LoginContract>(driver, LoginContract) {
    fun signIn(email: String, password: String) = apply {
        driver.typeText(screen.email, email)
        driver.typeText(screen.password, password)
        driver.tap(screen.submit)
    }

    fun assertError(text: String) = apply { driver.assertTextEquals(screen.error, text) }
}
```

```swift
final class LoginRobot: KifRobot {
    @discardableResult
    func signIn(email: String, password: String) throws -> Self {
        try driver.typeText(email, into: Ids.email)
        try driver.typeText(password, into: Ids.password)
        try driver.tap(Ids.submit)
        return self
    }
}

try LoginRobot(driver: driver).signIn(email: "ann@example.test", password: "wrong")
```

**Когда нужен:** одни и те же шаги повторяются в трёх и более тестах. Для одного-двух тестов пишите команды `driver`
прямо в тесте.

## 8. Готовые приёмы

### Прокрутить к элементу

Автоматической прокрутки нет: элемент за краем экрана считается невидимым.

```kotlin
composeTest.onNodeWithTag(Ids.save.value).performScrollTo()                           // обычный Column
composeTest.onNodeWithTag(Ids.list.value).performScrollToNode(hasTestTag("row.80"))   // LazyColumn
driver.tap(Ids.save)
```

В Swift прокрутите `UIScrollView` экрана: готовая функция `scroll(until:)` есть в `CookbookTests.swift`.

### Долгое нажатие и свайп

```kotlin
composeTest.onNodeWithTag(Ids.card.value).performTouchInput { longClick() }
composeTest.onNodeWithTag(Ids.card.value).performTouchInput { swipeLeft() }
```

В SwiftUI добавьте элементу `.accessibilityAction(named: "Delete") { ... }` (это полезно и для VoiceOver) и
вызовите `try driver.performAccessibilityAction(named: "Delete", on: id)`.

### Диалог или шторка

Отдельных команд нет, элементы ищутся так же, как на экране:

```kotlin
driver.tap(Ids.delete)
driver.assertVisible(Ids.dialogTitle)
driver.tap(Ids.dialogConfirm)
driver.assertNotVisible(Ids.dialogTitle)
```

### Состояние загрузки

Замедлите ответ сервера и проверьте экран до и после него:

```kotlin
stub.on("POST", "/api/login") { KifNetworkStub.Response(body = json, delay = 700.milliseconds) }

driver.tap(Ids.submit)
driver.assertEnabled(Ids.submit, enabled = false)      // идёт загрузка
driver.assertTextEquals(Ids.greeting, "Welcome, Ann")  // ответ пришёл
```

### Переход на другой экран

```kotlin
driver.waitUntil("home opened") { navigator.last == "home" }
```

### Элемент без идентификатора

```kotlin
composeTest.onNodeWithText("Open").performClick()
```

Это запасной путь: тест сломается при смене текста или языка. Лучше добавить идентификатор.

### Поле пароля

В Compose проверка текста видит точки, а не пароль. Проверяйте то, что ушло в заглушку сервера.

### Размер, положение и время появления

```kotlin
val elapsed = driver.measureAppearance(LoginContract.submit)
driver.assertAppearsWithin(LoginContract.submit, 5.seconds)

val frame = driver.frame(LoginContract.submit)
driver.assertSize(LoginContract.submit, width = frame.width, height = frame.height)
driver.assertPosition(LoginContract.submit, x = frame.x, y = frame.y)
```

```swift
let elapsed = try driver.measureAppearance(LoginKifIds.submit)
try driver.assertAppearsWithin(LoginKifIds.submit, 5)

let frame = try driver.frame(LoginKifIds.submit)
try driver.assertSize(LoginKifIds.submit, width: frame.width, height: frame.height)
try driver.assertPosition(LoginKifIds.submit, x: frame.x, y: frame.y)
```

Размер и положение — в пунктах iOS или dp Android. Если известны точные значения из макета, подставьте их вместо `frame`. Время — настенные часы, включая ожидание драйвера.

## 9. Что и как проверять

- **Один тест — один сценарий.** В имени пишите, что должно произойти: `wrongPasswordShowsError`.
- **Проверяйте то, что видит пользователь:** текст, активность кнопки, появление экрана. Затем то, что ушло
  наружу: запрос, сохранённое значение, переход.
- **Тесты не зависят друг от друга.** Создавайте заглушки заново в каждом тесте.
- **Убедитесь, что тест умеет падать.** Сломайте экран на минуту или поменяйте ожидаемое значение: тест, который
  никогда не падал, может ничего не проверять.
- **Не пишите KIF-тест там, где хватит unit-теста.** Расчёты и логику ViewModel быстрее проверить без экрана.
- **Оставьте обычным UI-тестам** системные разрешения, сворачивание приложения и переходы из других приложений.

С чего начать новый экран: успешный сценарий, ошибка сервера, пустые или неверные данные.

## 10. Если тест упал

| Сообщение | Что проверить |
| --- | --- |
| `waiting for 'x' to be displayed` | Есть ли идентификатор на элементе; не за краем ли он экрана; вернула ли заглушка данные; нет ли двух элементов с этим id. На iOS в сообщении есть список видимых идентификаторов. |
| `waiting for 'x' to be text '...'` | Текст другой или на другом языке. Берите строку из ресурсов приложения. |
| `waiting for 'x' to be enabled` | Заполнены ли все поля, закончилась ли загрузка. |
| `2 displayed elements have id 'x'` | Идентификатор не уникален. |
| Нажатие прошло, но ничего не случилось (Android 15+) | Элемент под системной панелью. Добавьте отступ в `setContent`. |
| `Call show(_:) before using the driver` | В Swift забыли `show(...)`. |
| Ошибка Koin | В тестовый модуль не добавлена зависимость экрана. |
