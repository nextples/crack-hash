# CrackHash

![Архитектура системы](<arch.png>)

`CrackHash` - распределенная система подбора исходной строки по MD5-хэшу. 
Внешний клиент работает только с `manager` по HTTP, а распределение задач, ретраи и сбор результатов между `manager` и `workers` идут через RabbitMQ.
Состояние запросов и прогресс сохраняются в MongoDB Replica Set.

## Развертывание и конфигурация

### Требования

- Docker Engine и Docker Compose

### Полный запуск через Docker Compose

Это основной способ развернуть всю систему целиком.

Соберите и поднимите все контейнеры из корня репозитория:

```bash
docker compose up --build
```
- External API доступен по адресу `http://localhost:15672`
- RabbitMQ Management UI доступен по адресу `http://localhost:15672`, логин `guest`, пароль `guest`.
- Mongo Express доступен по адресу `http://localhost:8081`, логин `admin`, пароль `admin`.



### Основные параметры конфигурации

#### Manager

| Переменная                       | Назначение                                                  |
|----------------------------------|-------------------------------------------------------------|
| `MONGODB_REPLICATION_TIMEOUT_MS` | Таймаут ожидания majority-записи                            |
| `CRACKHASH_ALPHABET`             | Алфавит, по которому строится пространство поиска           |
| `WORKER_TASK_CHUNK_SIZE`         | Размер диапазона, публикуемого как одна задача              |
| `RABBITMQ_RETRY_INTERVAL_MS`     | Интервал фонового ретрая неопубликованных задач у `manager` |
| `RABBITMQ_TASK_RETRY_DELAY_MS`   | TTL retry queue                                             |

#### Worker

| Переменная                        | Назначение                                        |
|-----------------------------------|---------------------------------------------------|
| `CRACKHASH_ALPHABET`              | Алфавит, по которому строится пространство поиска |
| `WORKER_POOL_SIZE`                | Размер пула потоков обработки                     |
| `RABBITMQ_TASK_RETRY_DELAY_MS`    | Задержка перед повторной попыткой                 |
| `RABBITMQ_TASK_MAX_ATTEMPTS`      | Максимальное число попыток до отправки в DLQ      |

## External API

Внешний API предоставляет только `manager`.

### `POST /api/hash/crack`

Создает задачу на подбор строки по MD5-хэшу.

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
