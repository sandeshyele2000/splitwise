.PHONY: build run migrate test test-integration vet fmt check

build:
	go build -o ./bin/api ./cmd/api
	go build -o ./bin/migrate ./cmd/migrate

run:
	go run ./cmd/api

migrate:
	go run ./cmd/migrate

test:
	go test ./...

test-integration:
	@test -n "$$TEST_DATABASE_URL" || (echo 'Set TEST_DATABASE_URL first' && exit 1)
	go test -race -count=1 ./...

vet:
	go vet ./...

fmt:
	gofmt -w cmd internal

check: vet test
	@test -z "$$(gofmt -l cmd internal)" || (echo 'Run make fmt' && exit 1)
