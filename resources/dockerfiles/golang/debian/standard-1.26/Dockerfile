# Builder: tarik base image Go dari Zot Registry lokal
FROM registry.lab.internal:5000/base/golang/debian/standard-1.26:v1.0.0 AS builder

WORKDIR /workspace

# Copy dependensi & vendor duluan agar layer cache Docker optimal
COPY go.mod go.sum ./
COPY vendor/ ./vendor/
COPY . .

# Compile binary offline dari vendor: static binary (CGO=0) & ukuran ramping (-s -w)
RUN --network=none \
    test -f vendor/modules.txt && \
    CGO_ENABLED=0 GOTOOLCHAIN=local GOPROXY=off GOSUMDB=off \
    go build -mod=vendor -trimpath -ldflags="-s -w" \
    -o /bin/application .

# Runtime: image distroless super ringan tanpa shell & sudah non-root
FROM registry.lab.internal:5000/base/distroless/static-debian12:nonroot

# Ambil hanya file binary hasil compile dari stage builder
COPY --from=builder /bin/application /bin/application

# Jalankan sebagai user non-root (keamanan produksi) & eksekusi binary
USER 65532:65532
ENTRYPOINT ["/bin/application"]