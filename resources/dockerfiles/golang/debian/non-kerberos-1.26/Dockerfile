# Builder: tarik base image Go (dengan toolchain C/GCC untuk CGO) dari Zot Registry lokal
FROM registry.lab.internal:5000/base/golang/debian/non-kerberos-1.26:v1.0.0 AS builder

WORKDIR /workspace

# Copy dependensi & vendor duluan agar layer cache Docker optimal
COPY go.mod go.sum ./
COPY vendor/ ./vendor/
COPY . .

# Compile binary offline dari vendor: CGO aktif (butuh library C) & ukuran ramping (-s -w)
RUN --network=none \
    test -f vendor/modules.txt && \
    CGO_ENABLED=1 GOTOOLCHAIN=local GOPROXY=off GOSUMDB=off \
    go build -mod=vendor -trimpath -ldflags="-s -w" \
    -o /bin/application .

# Runtime: image distroless C/C++ (menyediakan glibc/libstdc++ untuk CGO) tanpa shell & sudah non-root
FROM registry.lab.internal:5000/base/distroless/cc-debian12:nonroot

# Ambil hanya file binary hasil compile dari stage builder
COPY --from=builder /bin/application /bin/application

# Jalankan sebagai user non-root (keamanan produksi) & eksekusi binary
USER 65532:65532
ENTRYPOINT ["/bin/application"]