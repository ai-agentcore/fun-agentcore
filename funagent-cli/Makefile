BINARY := fun
PKG    := funagent-cli
DIST   := dist
CLI_VERSION ?= dev
LDFLAGS := -X funagent-cli/cmd.version=$(CLI_VERSION)

.PHONY: build install tidy clean cross

build:
	go build -ldflags "$(LDFLAGS)" -o $(BINARY) .

install:
	go install .

tidy:
	go mod tidy

clean:
	rm -rf $(BINARY) $(DIST)

# 交叉编译各平台二进制到 dist/
cross:
	@mkdir -p $(DIST)
	GOOS=darwin  GOARCH=arm64 go build -ldflags "$(LDFLAGS)" -o $(DIST)/$(BINARY)-darwin-arm64 .
	GOOS=darwin  GOARCH=amd64 go build -ldflags "$(LDFLAGS)" -o $(DIST)/$(BINARY)-darwin-amd64 .
	GOOS=linux   GOARCH=amd64 go build -ldflags "$(LDFLAGS)" -o $(DIST)/$(BINARY)-linux-amd64 .
	GOOS=linux   GOARCH=arm64 go build -ldflags "$(LDFLAGS)" -o $(DIST)/$(BINARY)-linux-arm64 .
	GOOS=windows GOARCH=amd64 go build -ldflags "$(LDFLAGS)" -o $(DIST)/$(BINARY)-windows-amd64.exe .
