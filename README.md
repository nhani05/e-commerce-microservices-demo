# Spring Boot Microservices
This repository contains the latest source code of the spring-boot-microservices tutorial

You can watch the tutorial on Youtube [here](https://youtu.be/yn_stY3HCr8?si=EjrBEUl0P-bzSWRG)

## MVP demo (recommended)

Use this small local stack to learn the main microservices concepts without first setting up Kubernetes, Keycloak, or the monitoring stack.

### What the demo runs

- API Gateway on port `9000` as the single entry point; authentication is intentionally disabled in the `mvp` profile.
- Product Service on port `8080`, storing products in MongoDB.
- Order Service on port `8081`, storing orders in its own MySQL database and making a synchronous HTTP call to Inventory Service.
- Inventory Service on port `8082`, using a separate MySQL database.
- Kafka plus Schema Registry for the asynchronous `order-placed` event; Notification Service consumes the event and sends a demo email to Mailpit.
- Angular demo UI on port `4200`, Mailpit UI on port `8025`; use `docker compose -f docker-compose.mvp.yml logs -f notification-service` to follow event consumption.

The two SQL services use separate databases on one MySQL server to keep the demo lightweight. Each service owns its schema; production deployments can give them separate database instances.

### Services and ports

The MVP stack is defined in `docker-compose.mvp.yml`. Ports in the **Host** column are published on your computer; internal-only ports are reachable by other containers using the Compose service name.

| Service | Port(s) | Host access | Purpose |
| --- | --- | --- | --- |
| `frontend` | container `80` | `4200` | Angular demo shop: `http://localhost:4200` |
| `api-gateway` | `9000` | `9000` | API entry point and Swagger UI: `http://localhost:9000/swagger-ui.html` |
| `product-service` | `8080` | `8080` | Product API and Swagger UI |
| `order-service` | `8081` | `8081` | Order API and Swagger UI |
| `inventory-service` | `8082` | `8082` | Inventory API and Swagger UI |
| `notification-service` | None | Not published | Kafka event consumer; no HTTP endpoint |
| `mongodb` | `27017` | Internal only | Product database |
| `mysql` | `3306` | Internal only | Order and inventory databases |
| `zookeeper` | `2181` | Internal only | Kafka coordination |
| `broker` | `29092`, `9092` | Not published | Kafka listeners; services connect to `broker:29092` |
| `schema-registry` | `8081` | Internal only | Kafka Avro schema registry |
| `mailpit` | UI `8025`, SMTP `1025` | UI `8025`; SMTP internal only | View demo emails at `http://localhost:8025`; Notification Service sends to `mailpit:1025` |

The separate `docker-compose.yml` file starts the full infrastructure stack. Its published host-to-container ports are:

| Service | Host -> container port | Purpose |
| --- | --- | --- |
| `mongodb` | `27017 -> 27017` | MongoDB |
| `mysql` | `3306 -> 3306` | MySQL |
| `zookeeper` | `2181 -> 2181` | ZooKeeper client connection |
| `broker` | `9092 -> 9092`, `29092 -> 29092` | Kafka listeners |
| `schema-registry` | `8085 -> 8081` | Schema Registry |
| `kafka-ui` | `8086 -> 8080` | Kafka UI |
| `keycloak-mysql` | Not published (`3306` internal) | Keycloak database |
| `keycloak` | `8181 -> 8080` | Keycloak Admin Console |
| `loki` | `3100 -> 3100` | Log aggregation |
| `prometheus` | `9090 -> 9090` | Metrics and Prometheus UI |
| `tempo` | `3110 -> 3100`, `9411 -> 9411` | Tracing and Zipkin receiver |
| `grafana` | `3000 -> 3000` | Grafana dashboards |

The two Compose files represent different deployment profiles. Use the MVP port table for the demo application; services marked internal-only are not directly accessible from the host.

### Start

Requirements: Java 21, Maven, and Docker with the Compose plugin. Maven builds the five services once; Docker then packages the jars into small runtime images.

```shell
mvn -B -ntp -Dmaven.test.skip=true package
docker compose -f docker-compose.mvp.yml up --build
```

Open `http://localhost:4200` for the demo shop, `http://localhost:8025` for captured emails, and `http://localhost:9000/swagger-ui.html` for API documentation. On a fresh database, choose **Nạp 4 sản phẩm mẫu** in the shop; these sample SKUs already have inventory records. Stop the stack with `Ctrl+C`, then run `docker compose -f docker-compose.mvp.yml down`. Demo data is kept in named volumes; `docker compose -f docker-compose.mvp.yml down -v` removes that data.

### Test APIs with Swagger UI

Open `http://localhost:9000/swagger-ui.html`. Use the API selector to switch between Product, Order, and Inventory Service. Expand an operation, select **Try it out**, enter any required parameters or request body, then select **Execute**. Requests go through the API Gateway, and the `mvp` profile does not require a Keycloak token.

The UI documents `GET` and `POST /api/product`, `GET` and `POST /api/order`, and `GET /api/inventory`. For an order, use a seeded inventory SKU such as `iphone_15`; the order request also needs a price, quantity, and buyer email/name. The same OpenAPI specs are available at `/aggregate/product-service/v3/api-docs`, `/aggregate/order-service/v3/api-docs`, and `/aggregate/inventory-service/v3/api-docs` on port `9000`.

### Try the flow

Check that inventory has the seeded SKU and stock:

```shell
curl "http://localhost:9000/api/inventory?skuCode=iphone_15&quantity=2"
```

Create a product in MongoDB:

```shell
curl -X POST http://localhost:9000/api/product \
  -H 'Content-Type: application/json' \
  -d '{"name":"iPhone 15","description":"MVP demo product","skuCode":"iphone_15","price":999.00}'
```

Place an order. Order Service checks Inventory Service over HTTP, saves the order, then publishes an Avro event to Kafka. Notification Service consumes that event and sends an email that appears in Mailpit:

```shell
curl -X POST http://localhost:9000/api/order \
  -H 'Content-Type: application/json' \
  -d '{"skuCode":"iphone_15","price":999.00,"quantity":2,"userDetails":{"email":"learner@example.com","firstName":"Demo","lastName":"Learner"}}'
```

The UI also lets you create products, check stock, place orders, and browse saved orders. View saved orders with `curl http://localhost:9000/api/order`, then inspect the email at `http://localhost:8025`.

### Concepts shown

- API Gateway routes client traffic; Docker Compose service names provide internal DNS for service-to-service calls.
- Order-to-Inventory is synchronous HTTP; Order-to-Notification is asynchronous Kafka messaging.
- Product, Order, and Inventory own their data separately; one service does not read another service's database.
- This MVP runs one instance of each service, so it demonstrates routing, not horizontal load balancing. Kubernetes manifests are a separate, more advanced deployment path.

## Services Overview

- Product Service
- Order Service
- Inventory Service
- Notification Service
- API Gateway using Spring Cloud Gateway MVC
- Shop Frontend using Angular 18

## Tech Stack

The technologies used in this project are:

- Spring Boot
- Angular
- Mongo DB
- MySQL
- Kafka
- Keycloak
- Test Containers with Wiremock
- Grafana Stack (Prometheus, Grafana, Loki and Tempo)
- API Gateway using Spring Cloud Gateway MVC
- Kubernetes


## Application Architecture
![image](https://github.com/user-attachments/assets/d4ef38bd-8ae5-4cc7-9ac5-7a8e5ec3c969)

## How to run the frontend application

Make sure you have the following installed on your machine:

- Node.js
- NPM
- Angular CLI

Run the following commands to start the frontend application

```shell
cd frontend
npm install
npm run start
```
## How to build the backend services

Run the following command to build and package the backend services into a docker container

```shell
mvn spring-boot:build-image -DdockerPassword=<your-docker-account-password>
```

The above command will build and package the services into a docker container and push it to your docker hub account.

## How to run the backend services

Make sure you have the following installed on your machine:

- Java 21
- Docker
- Kind Cluster - https://kind.sigs.k8s.io/docs/user/quick-start/#installation

### Start Kind Cluster
    
Run the k8s/kind/create-kind-cluster.sh script to create the kind Kubernetes cluster

```shell
./k8s/kind/create-kind-cluster.sh
```
This will create a kind cluster and pre-load all the required docker images into the cluster, this will save you time downloading the images when you deploy the application.

### Deploy the infrastructure

Run the k8s/manisfests/infrastructure.yaml file to deploy the infrastructure

```shell
kubectl apply -f k8s/manifests/infrastructure.yaml
```

### Deploy the services

Run the k8s/manifests/applications.yaml file to deploy the services

```shell
kubectl apply -f k8s/manifests/applications.yaml
```

### Access the API Gateway

To access the API Gateway, you need to port-forward the gateway service to your local machine

```shell
kubectl port-forward svc/gateway-service 9000:9000
```

### Access the Keycloak Admin Console
To access the Keycloak admin console, you need to port-forward the keycloak service to your local machine

```shell
kubectl port-forward svc/keycloak 8080:8080
```

### Access the Grafana Dashboards
To access the Grafana dashboards, you need to port-forward the grafana service to your local machine

```shell
kubectl port-forward svc/grafana 3000:3000
```
