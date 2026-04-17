# CrackHash

`CrackHash` - распределенная система подбора исходной строки по MD5-хэшу. Внешний клиент работает только с `manager` по HTTP, а распределение задач, ретраи и сбор результатов между `manager` и `workers` идут через RabbitMQ. Состояние запросов и прогресс сохраняются в MongoDB Replica Set.

## Архитектура

### Визуализация компонентов и путей взаимодействия

```mermaid
flowchart LR
    client["External client"]

    subgraph app["CrackHash application"]
        manager["Manager\nSpring Boot"]

        subgraph rabbit["RabbitMQ"]
            taskEx["tasks exchange"]
            taskQ["worker.tasks queue"]
            retryEx["tasks.retry exchange"]
            retryQ["worker.tasks.retry queue\nTTL -> task queue"]
            resultEx["results exchange"]
            resultQ["manager.results queue"]
            dlqEx["tasks.dlq exchange"]
            dlqQ["worker.tasks.dlq queue"]
        end

        worker1["Worker 1"]
        worker2["Worker 2"]
        worker3["Worker 3"]

        subgraph mongo["MongoDB Replica Set rs0"]
            mongoPrimary["mongodb-primary"]
            mongoSecondary1["mongodb-secondary-1"]
            mongoSecondary2["mongodb-secondary-2"]
        end
    end

    client -->|"POST /api/hash/crack\nGET /api/hash/status"| manager
    manager -->|"save request / progress / task states"| mongoPrimary
    mongoPrimary -->|"replication"| mongoSecondary1
    mongoPrimary -->|"replication"| mongoSecondary2

    manager -->|"publish WorkerTaskRequest"| taskEx
    taskEx --> taskQ
    taskQ --> worker1
    taskQ --> worker2
    taskQ --> worker3

    worker1 -->|"success / validation error"| resultEx
    worker2 -->|"success / validation error"| resultEx
    worker3 -->|"success / validation error"| resultEx
    resultEx --> resultQ
    resultQ -->|"aggregate results"| manager

    worker1 -->|"transient failure"| retryEx
    worker2 -->|"transient failure"| retryEx
    worker3 -->|"transient failure"| retryEx
    retryEx --> retryQ
    retryQ -->|"after TTL"| taskQ

    worker1 -->|"max attempts exceeded"| dlqEx
    worker2 -->|"max attempts exceeded"| dlqEx
    worker3 -->|"max attempts exceeded"| dlqEx
    dlqEx --> dlqQ
    dlqQ -->|"mark task as DLQ / ERROR"| manager
```

### Роли компонентов

- `manager`:
  принимает внешний HTTP-трафик, разбивает пространство поиска на чанки, публикует задачи в RabbitMQ, собирает результаты, сохраняет состояние запросов в MongoDB.
- `worker1..worker3`:
  читают сообщения из общей очереди задач, перебирают комбинации в своих диапазонах, отправляют результат обратно в RabbitMQ.
- `RabbitMQ`:
  транспорт между `manager` и `workers`; отдельные exchanges/queues используются для основных задач, ретраев и DLQ.
- `MongoDB Replica Set`:
  постоянное хранилище запросов, прогресса, найденных совпадений, статусов задач и информации о задачах, попавших в DLQ.

### Как проходит запрос

1. Клиент вызывает `POST /api/hash/crack` на `manager`.
2. `manager` создает `requestId`, сохраняет запрос в MongoDB и асинхронно планирует диапазоны `startIndex..endIndex`.
3. Для каждого диапазона `manager` публикует `WorkerTaskRequest` в `crackhash.tasks`.
4. Любой свободный `worker` забирает задачу из `crackhash.worker.tasks` и перебирает свою часть пространства поиска.
5. При успехе или бизнес-ошибке `worker` публикует `WorkerTaskResponse` в `crackhash.results`.
6. Если обработка упала по временной причине, `worker` отправляет сообщение в retry-очередь; после TTL оно автоматически возвращается в очередь задач.
7. Если число попыток превышено, `worker` отправляет сообщение в DLQ.
8. `manager` слушает очереди результатов и DLQ, обновляет прогресс, агрегирует найденные слова и отдает состояние через `GET /api/hash/status`.

## Развертывание и конфигурация

### Требования

- Docker Engine и Docker Compose
- JDK 17, если планируется локальный запуск без контейнеров

### Вариант 1. Полный запуск через Docker Compose

Это основной способ развернуть всю систему целиком.

1. Соберите и поднимите все контейнеры из корня репозитория:

```bash
docker compose up --build
```

2. Дождитесь старта инфраструктуры:
   - `mongodb-primary`, `mongodb-secondary-1`, `mongodb-secondary-2`
   - `mongodb-init-replica` инициализирует Replica Set `rs0`
   - `rabbitmq`

3. После этого стартуют прикладные сервисы:
   - `manager`
   - `worker1`
   - `worker2`
   - `worker3`

4. Проверьте доступность внешних точек:
   - `manager`: `http://localhost:8080`
   - RabbitMQ Management UI: `http://localhost:15672`
   - MongoDB primary: `localhost:27017`
   - MongoDB secondary nodes: `localhost:27018`, `localhost:27019`

5. Для остановки стенда:

```bash
docker compose down
```

6. Для остановки с удалением томов данных:

```bash
docker compose down -v
```

### Что именно поднимает compose

- 3 контейнера MongoDB, объединенные в Replica Set `rs0`
- 1 служебный контейнер `mongodb-init-replica` для `rs.initiate(...)`
- 1 контейнер RabbitMQ с management-плагином
- 1 контейнер `manager`
- 3 контейнера `worker`

### Пошаговая конфигурация сервисов

#### 1. MongoDB Replica Set

- `mongodb-primary` слушает `27017`
- `mongodb-secondary-1` проброшен на `27018`
- `mongodb-secondary-2` проброшен на `27019`
- Инициализация выполняется скриптами:
  - `mongo/init-replica-set.sh`
  - `mongo/init-replica-set.js`
- Конфигурация Replica Set:
  - имя: `rs0`
  - primary: `mongodb-primary:27017`
  - secondaries: `mongodb-secondary-1:27017`, `mongodb-secondary-2:27017`

#### 2. RabbitMQ

- AMQP порт: `5672`
- Management UI: `15672`
- Учетные данные по умолчанию: `guest / guest`
- Очереди и exchanges создаются приложением при старте:
  - `crackhash.tasks`
  - `crackhash.worker.tasks`
  - `crackhash.tasks.retry`
  - `crackhash.worker.tasks.retry`
  - `crackhash.tasks.dlq`
  - `crackhash.worker.tasks.dlq`
  - `crackhash.results`
  - `crackhash.manager.results`

#### 3. Manager

- HTTP порт: `8080`
- Подключение к MongoDB идет по строке с Replica Set:

```text
mongodb://mongodb-primary:27017,mongodb-secondary-1:27017,mongodb-secondary-2:27017/crackhash?replicaSet=rs0&readPreference=primary&w=majority&wtimeoutMS=15000
```

- `manager`:
  - пишет состояние запроса в MongoDB
  - публикует задачи в RabbitMQ
  - читает результаты и сообщения DLQ из RabbitMQ
  - после рестарта восстанавливает незавершенные запросы из MongoDB и повторно пытается отправить неочереденные задачи

#### 4. Workers

- В `docker-compose.yml` поднимаются три экземпляра одного и того же сервиса.
- Все `workers` читают из общей очереди `crackhash.worker.tasks`.
- Размер пула потоков задается через `WORKER_POOL_SIZE`.
- При временной ошибке задача уходит в retry queue.
- После превышения `RABBITMQ_TASK_MAX_ATTEMPTS` задача уходит в DLQ.

### Основные параметры конфигурации

#### Manager

| Переменная | Значение по умолчанию | Назначение |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP-порт `manager` |
| `MONGODB_URI` | `mongodb://localhost:27017,localhost:27018,localhost:27019/crackhash?replicaSet=rs0&readPreference=primary&w=majority&wtimeoutMS=15000` | Подключение к MongoDB Replica Set |
| `MONGODB_REPLICATION_TIMEOUT_MS` | `15000` | Таймаут ожидания majority-записи |
| `CRACKHASH_ALPHABET` | `abcdefghijklmnopqrstuvwxyz0123456789` | Алфавит, по которому строится пространство поиска |
| `WORKER_TASK_CHUNK_SIZE` | `100000` | Размер диапазона, публикуемого как одна задача |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | RabbitMQ port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `RABBITMQ_TASK_EXCHANGE` | `crackhash.tasks` | Exchange для задач |
| `RABBITMQ_TASK_QUEUE` | `crackhash.worker.tasks` | Основная очередь задач |
| `RABBITMQ_TASK_ROUTING_KEY` | `worker.task` | Routing key для задач |
| `RABBITMQ_TASK_RETRY_EXCHANGE` | `crackhash.tasks.retry` | Exchange для повторной отправки |
| `RABBITMQ_TASK_RETRY_QUEUE` | `crackhash.worker.tasks.retry` | Retry queue |
| `RABBITMQ_TASK_RETRY_ROUTING_KEY` | `worker.task.retry` | Routing key retry-сообщений |
| `RABBITMQ_TASK_DLQ_EXCHANGE` | `crackhash.tasks.dlq` | DLQ exchange |
| `RABBITMQ_TASK_DLQ_QUEUE` | `crackhash.worker.tasks.dlq` | DLQ queue |
| `RABBITMQ_TASK_DLQ_ROUTING_KEY` | `worker.task.dlq` | Routing key DLQ |
| `RABBITMQ_RESULT_EXCHANGE` | `crackhash.results` | Exchange результатов |
| `RABBITMQ_RESULT_QUEUE` | `crackhash.manager.results` | Очередь результатов для `manager` |
| `RABBITMQ_RESULT_ROUTING_KEY` | `worker.result` | Routing key результатов |
| `RABBITMQ_RETRY_INTERVAL_MS` | `5000` | Интервал фонового ретрая неопубликованных задач у `manager` |
| `RABBITMQ_TASK_RETRY_DELAY_MS` | `5000` | TTL retry queue |

#### Worker

| Переменная | Значение по умолчанию | Назначение |
| --- | --- | --- |
| `CRACKHASH_ALPHABET` | `abcdefghijklmnopqrstuvwxyz0123456789` | Алфавит по умолчанию |
| `WORKER_POOL_SIZE` | `4` | Размер пула потоков обработки |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | RabbitMQ port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `RABBITMQ_TASK_EXCHANGE` | `crackhash.tasks` | Exchange задач |
| `RABBITMQ_TASK_QUEUE` | `crackhash.worker.tasks` | Общая очередь задач |
| `RABBITMQ_TASK_ROUTING_KEY` | `worker.task` | Routing key задач |
| `RABBITMQ_TASK_RETRY_EXCHANGE` | `crackhash.tasks.retry` | Retry exchange |
| `RABBITMQ_TASK_RETRY_QUEUE` | `crackhash.worker.tasks.retry` | Retry queue |
| `RABBITMQ_TASK_RETRY_ROUTING_KEY` | `worker.task.retry` | Routing key retry |
| `RABBITMQ_TASK_DLQ_EXCHANGE` | `crackhash.tasks.dlq` | DLQ exchange |
| `RABBITMQ_TASK_DLQ_QUEUE` | `crackhash.worker.tasks.dlq` | DLQ queue |
| `RABBITMQ_TASK_DLQ_ROUTING_KEY` | `worker.task.dlq` | Routing key DLQ |
| `RABBITMQ_RESULT_EXCHANGE` | `crackhash.results` | Exchange результатов |
| `RABBITMQ_RESULT_QUEUE` | `crackhash.manager.results` | Очередь, куда читает `manager` |
| `RABBITMQ_RESULT_ROUTING_KEY` | `worker.result` | Routing key результатов |
| `RABBITMQ_TASK_RETRY_DELAY_MS` | `5000` | Задержка перед повторной попыткой |
| `RABBITMQ_TASK_MAX_ATTEMPTS` | `3` | Максимальное число попыток до отправки в DLQ |

### Вариант 2. Локальный запуск без Docker Compose

Если нужен ручной запуск по компонентам:

1. Поднимите MongoDB Replica Set `rs0`.
2. Поднимите RabbitMQ.
3. Запустите `manager`, передав `MONGODB_URI` и параметры RabbitMQ.
4. Запустите нужное количество экземпляров `worker` с теми же настройками RabbitMQ.
5. Убедитесь, что все сервисы используют одинаковые значения:
   - `CRACKHASH_ALPHABET`
   - названия exchanges/queues/routing keys
   - `RABBITMQ_TASK_RETRY_DELAY_MS`

## External API

Внешний API предоставляет только `manager`.

### `POST /api/hash/crack`

Создает асинхронную задачу на подбор строки по MD5-хэшу.

Request body:

```json
{
  "hash": "0cc175b9c0f1b6a831c399e269772661",
  "maxLength": 2
}
```

Поля:

- `hash` - MD5-хэш в hex-формате, ровно 32 символа.
- `maxLength` - максимальная длина перебираемой строки, положительное целое число.

Response `200 OK`:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4"
}
```

Пример:

```bash
curl -X POST http://localhost:8080/api/hash/crack \
  -H "Content-Type: application/json" \
  -d "{\"hash\":\"0cc175b9c0f1b6a831c399e269772661\",\"maxLength\":2}"
```

Пример ошибки валидации `400 Bad Request`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "hash: hash must contain exactly 32 hexadecimal characters",
  "path": "/api/hash/crack"
}
```

### `GET /api/hash/status?requestId=<uuid>`

Возвращает текущее состояние задачи.

Пример:

```bash
curl "http://localhost:8080/api/hash/status?requestId=3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4"
```

Ответ во время выполнения:

```json
{
  "status": "IN_PROGRESS",
  "progress": 66,
  "data": null,
  "dlqTasks": []
}
```

Успешное завершение:

```json
{
  "status": "READY",
  "progress": 100,
  "data": ["a"],
  "dlqTasks": []
}
```

Частичный успех с ошибками:

```json
{
  "status": "ERROR",
  "progress": 100,
  "data": ["a"],
  "dlqTasks": [
    {
      "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
      "startIndex": "100000",
      "endIndex": "200000",
      "attempts": 4,
      "errorMessage": "Unknown worker failure"
    }
  ]
}
```

Поля ответа:

- `status`:
  `IN_PROGRESS`, `READY`, `ERROR`.
- `progress`:
  процент завершенных подзадач `manager`.
- `data`:
  найденные совпадения без дублей; при `IN_PROGRESS` может быть `null`, если результатов еще нет.
- `dlqTasks`:
  список задач, окончательно попавших в DLQ.

Если `requestId` не найден, `manager` возвращает `404 Not Found`.

Пример `404 Not Found`:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "request not found: 3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "path": "/api/hash/status"
}
```

## Внутренние контракты сообщений

Эти контракты не являются external API, но полезны для сопровождения системы.

### Сообщение задачи `WorkerTaskRequest`

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "hash": "0cc175b9c0f1b6a831c399e269772661",
  "alphabet": "abcdefghijklmnopqrstuvwxyz0123456789",
  "maxLength": 2,
  "startIndex": "0",
  "endIndex": "100000"
}
```

### Сообщение результата `WorkerTaskResponse`

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "status": "SUCCESS",
  "matches": ["a"],
  "errorMessage": null
}
```
