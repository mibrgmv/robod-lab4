# Лабораторная работа № 4. Формат .marat и Spark DataSource V2

Один файл хранит схему и записи. Java-класс `MaratWriter` создаёт файл, а Spark читает его через зарегистрированный источник `marat`.

```java
Dataset<Row> data = spark.read().format("marat").load("data/products.marat");
```

Проект использует Java 17, Maven и Spark SQL 3.5.9 для Scala 2.12. Spark запускается в Docker Compose в режиме Standalone с одним master и одним worker.

## Команды для теста

### Подготовка перед защитой

Запусти Docker и выполни команды из корня проекта.

```bash
mvn clean package
docker compose up -d
```

Дождись, пока в [Spark Master UI](http://localhost:8080) появится один worker со статусом `ALIVE`. Порты 8080 и 8081 должны быть свободны. После подготовки каждый блок ниже можно копировать и запускать отдельно.

### 1. Прочитать три датасета за один запуск Spark

```bash
head -n 1 data/products.marat data/weather.marat data/players.marat

docker compose exec -T -w /opt/lab spark-master /opt/spark/bin/spark-submit \
    --class ru.itmo.lab4.App \
    --master spark://spark-master:7077 \
    --deploy-mode client \
    --driver-java-options "-Dfile.encoding=UTF-8 -Dlog4j.configurationFile=/opt/lab/log4j2.properties" \
    --executor-memory 512m \
    --conf spark.driver.host=spark-master \
    --conf spark.ui.showConsoleProgress=false \
    /opt/lab/target/marat.jar \
    data/products.marat data/weather.marat data/players.marat
```

У товаров три поля, у погоды четыре, у игроков пять. Колонка типа `double` в каждом файле стоит на своей позиции.

В выводе каждого файла покажи четыре вещи.

- `printSchema()` выводит схему, которую источник построил по заголовку. В `App` нет вызова `.schema(...)`.
- `explain()` выводит физический план. Найди в нём `BatchScan` и `MaratScan(...)` с путём к файлу. Так видно, какой коннектор Spark выбрал для пакетного чтения.
- `show(false)` выводит записи. Заголовок пропущен, кириллица и пробелы в названиях городов сохранены.
- `agg()` считает строки и максимум первой колонки типа `double`. Приложение выбирает её по типу из полученной схемы.

| Файл | Колонки в порядке чтения | Строк | Ожидаемый максимум |
| --- | --- | ---: | --- |
| [products.marat](data/products.marat) | id, name, amount | 5 | `max_amount = 1500.5` |
| [weather.marat](data/weather.marat) | city, temperature, humidity, sky | 4 | `max_temperature = 11.5` |
| [players.marat](data/players.marat) | player, year, team, games, avg_points | 3 | `max_avg_points = 24.3` |

У товаров максимум равен `1500.5`. При сравнении строк по алфавиту победило бы `89.9`. На этом примере удобно показать, что Spark работает с числами.

### 2. Создать файлы через writer и прочитать один из них

```bash
java -cp target/marat.jar ru.itmo.lab4.SampleData target/demo
cat target/demo/weather.marat

docker compose exec -T -w /opt/lab spark-master /opt/spark/bin/spark-submit \
    --class ru.itmo.lab4.App \
    --master spark://spark-master:7077 \
    --deploy-mode client \
    --driver-java-options "-Dfile.encoding=UTF-8 -Dlog4j.configurationFile=/opt/lab/log4j2.properties" \
    --executor-memory 512m \
    --conf spark.driver.host=spark-master \
    --conf spark.ui.showConsoleProgress=false \
    /opt/lab/target/marat.jar \
    target/demo/weather.marat
```

Writer создаст три файла в `target/demo`. Сравни содержимое `weather.marat` с выводом Spark. В таблице должны быть четыре города, а заголовок должен стать схемой.

### 3. Изменить схему без пересборки JAR

```bash
sed '1s/id:long/code:string/' data/products.marat > target/changed.marat

docker compose exec -T -w /opt/lab spark-master /opt/spark/bin/spark-submit \
    --class ru.itmo.lab4.App \
    --master spark://spark-master:7077 \
    --deploy-mode client \
    --driver-java-options "-Dfile.encoding=UTF-8 -Dlog4j.configurationFile=/opt/lab/log4j2.properties" \
    --executor-memory 512m \
    --conf spark.driver.host=spark-master \
    --conf spark.ui.showConsoleProgress=false \
    /opt/lab/target/marat.jar \
    data/products.marat target/changed.marat
```

В первом выводе будет `id: long`, во втором появится `code: string`. Число записей и максимум совпадут. Исходный файл останется без изменений.

### Остановить кластер

```bash
docker compose down
```

## Устройство файла

```text
#MARAT|1|id:long|name:string|amount:double
1|Laptop|1500.5
2|Mouse|25.99
```

```mermaid
flowchart TB
    subgraph header["Первая строка · схема"]
        direction LR
        magic["#MARAT"] --- version["1"] --- id["id:long"] --- name["name:string"] --- amount["amount:double"]
    end
    subgraph row["Вторая строка · первая запись"]
        v1["1"] ~~~ v2["Laptop"] ~~~ v3["1500.5"]
    end
    id --> v1
    name --> v2
    amount --> v3
    v1 --> long["LongType"]
    v2 --> string["StringType"]
    v3 --> double["DoubleType"]
```

- Файл записывается в UTF-8. Разделитель полей — вертикальная черта `|`.
- Заголовок начинается с `#MARAT|1|`. Далее следуют пары `имя:тип` в порядке полей записи.
- Имя соответствует `[A-Za-z_][A-Za-z0-9_]*`. Имена уникальны без учёта регистра.
- Типы версии 1 — `long`, `string`, `double`. Для дробной части используется точка.
- Одна строка содержит одну запись. Число полей совпадает с числом колонок. Файл только с заголовком даёт пустую таблицу.
- Пустая строка в поле `string` разрешена. Значения `null`, символ `|` и переносы строк внутри полей не поддерживаются. Экранирования нет.
- При ошибке чтения коннектор указывает путь и номер строки. Для некорректного числа также выводит имя колонки и ожидаемый тип.

## Как Spark читает .marat

```mermaid
sequenceDiagram
    participant W as MaratWriter
    participant F as Файл .marat
    participant D as Spark Driver
    participant P as MaratDataSource
    participant S as MaratTable и MaratScan
    participant E as Executor на worker
    W->>F: Записать заголовок и строки
    D->>P: load(path) и inferSchema
    P->>F: Прочитать заголовок
    P-->>D: StructType
    D->>S: Получить таблицу и построить Scan
    S-->>D: Batch, одна партиция и фабрика читателей
    D->>E: Передать путь, схему и фабрику
    E->>F: Открыть файл и сверить заголовок
    loop До конца файла
        E->>F: Прочитать следующую строку
        F-->>E: Текст записи
        E->>E: Разобрать поля и передать InternalRow в Spark
    end
    E-->>D: Результат действия show или агрегации
```

На этапе планирования драйвер определяет схему по заголовку. При выполнении задачи исполнитель открывает файл заново и проверяет, что схема не изменилась. Поэтому обоим контейнерам нужен один и тот же путь. Каждое действие над данными может запустить новое чтение.

### Где смотреть код

| Компонент | Ответственность |
| --- | --- |
| [format](src/main/java/ru/itmo/lab4/format) | Чистая Java. Правила схемы, разбор и запись строк, проверка типов |
| [SampleData](src/main/java/ru/itmo/lab4/SampleData.java) | Три примера использования writer |
| [MaratDataSource](src/main/java/ru/itmo/lab4/datasource/MaratDataSource.java) | Регистрация имени `marat` через [ServiceLoader](src/main/resources/META-INF/services/org.apache.spark.sql.sources.DataSourceRegister), получение схемы и таблицы |
| [MaratTable](src/main/java/ru/itmo/lab4/datasource/MaratTable.java) | Поддержка `BATCH_READ` и создание `ScanBuilder` |
| [MaratScan](src/main/java/ru/itmo/lab4/datasource/MaratScan.java) | План чтения, файловая партиция и фабрика читателей |
| [MaratPartitionReader](src/main/java/ru/itmo/lab4/datasource/MaratPartitionReader.java) и [MaratRows](src/main/java/ru/itmo/lab4/datasource/MaratRows.java) | Построчное чтение и преобразование в типы Spark, включая `UTF8String` |
| [App](src/main/java/ru/itmo/lab4/App.java) | Демонстрация чтения, плана и агрегации |

Один вызов `load(path)` читает один локальный файл в одной входной партиции. При передаче нескольких путей приложение последовательно открывает каждый файл в общей Spark-сессии. Коннектор поддерживает только batch-чтение. Writer запускается отдельно. Потоковая обработка, каталог и транзакции в проект не входят.
