.PHONY: setup dev api web test check format gen-api docker

setup:
	cd web && npm ci

dev:
	$(MAKE) -j2 api web

api:
	cd api && ./mvnw -q spring-boot:run

web:
	cd web && npm run dev

test:
	cd api && ./mvnw -q -B verify
	cd web && npm run test

check: test
	cd web && npm run lint && npm run format:check && npm run build

format:
	cd api && ./mvnw -q spotless:apply
	cd web && npm run format

gen-api:
	cd web && npm run gen:api

docker:
	docker build -t assessment-api api
	docker run --rm -p 8080:8080 assessment-api
