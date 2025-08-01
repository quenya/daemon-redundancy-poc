# Daemon 이중화 POC 프로젝트 설계

## 개요
- 외부 메시징 솔루션(RabbitMQ)에서 1초 간격으로 랜덤 메시지를 발행
- 두 개의 데몬(Spring Boot 기반)이 Active/Standby 구조로 동작
- 메시지 수신 시 임의의 비즈니스 로직 처리 후 local DB(H2)에 저장
- Active 데몬 장애 시 Standby가 Active로 승격, 장애 데몬 복구 시 Standby로 대기
- Active/Standby 전환 및 리더 선출은 Consul을 활용

## 기술 스택
- 언어: Java 17+
- 프레임워크: Spring Boot
- 빌드: Gradle
- DB: H2(내장, POC용)
- 메시징 솔루션: RabbitMQ(외부)
- 이중화/리더 선출: Consul(윈도우 지원, REST API, Spring 연동 쉬움)

## 시스템 구성
1. **RabbitMQ**
   - 외부에서 독립적으로 구동
   - 1초 간격 랜덤 메시지 발행 Publisher 별도 구현
2. **Daemon(Spring Boot)**
   - 2개 인스턴스 실행(Active/Standby)
   - Consul을 통한 리더 선출(Active/Standby 결정)
   - Active만 RabbitMQ 메시지 소비 및 비즈니스 처리
   - 메시지 처리 결과를 H2 DB에 저장
3. **Consul**
   - 리더 선출 및 Active/Standby 상태 관리
   - 장애 감지 및 자동 전환 지원

## 동작 시나리오
1. 두 데몬 모두 Consul에 등록, 리더 선출
2. 리더(Active)만 RabbitMQ 메시지 소비
3. 메시지 수신 시 비즈니스 로직 처리 및 DB 저장
4. Active 장애 시 Standby가 Consul을 통해 리더로 승격, 메시지 소비 시작
5. 장애 데몬 복구 시 Standby로 대기

## 구현 순서
1. RabbitMQ 외부 인스턴스 및 메시지 Publisher 구현
2. Consul 설치 및 연동(Spring Cloud Consul 등)
3. Daemon(Spring Boot)에서 Consul 기반 리더 선출 로직 구현
4. RabbitMQ Consumer 및 비즈니스 로직, DB 저장 구현
5. 장애/복구 시나리오 테스트

## 참고
- Consul은 윈도우에서 실행 가능하며, REST API 및 Spring Cloud Consul로 연동이 쉽다.
- RabbitMQ는 Docker 또는 윈도우용 바이너리로 구동 가능.
- H2 DB는 내장형으로 별도 설치 없이 사용 가능.

---

문의사항이나 세부 구현 요청 시 말씀해 주세요.

