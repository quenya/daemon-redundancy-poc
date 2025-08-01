# Daemon 이중화 POC 프로젝트

## 개요
외부 메시징 솔루션(RabbitMQ)을 통한 Active/Standby 구조의 데몬 이중화 시스템 POC

## 주요 기능
- RabbitMQ 메시지 소비 및 처리
- Consul 기반 Active/Standby 전환
- H2 데이터베이스 저장
- 장애 감지 및 자동 복구

## 기술 스택
- Java 17+
- Spring Boot
- Gradle
- RabbitMQ (메시징)
- Consul (리더 선출)
- H2 Database (로컬 DB)

## 실행 방법
1. RabbitMQ 서버 실행
2. Consul 서버 실행
3. 두 개의 데몬 인스턴스 실행
   ```bash
   ./gradlew bootRun --args='--server.port=8080'
   ./gradlew bootRun --args='--server.port=8081'
   ```

## 프로젝트 구조
- `/src/main/java` - 메인 애플리케이션 코드
- `/src/test/java` - 테스트 코드
- `daemon_poc_plan.md` - 상세 설계 문서

## 상태
🚧 개발 중 (POC 단계)
