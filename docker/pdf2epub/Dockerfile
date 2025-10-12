FROM ubuntu:focal

ENV DEBIAN_FRONTEND=noninteractive

RUN apt-get update -qq \
    && apt-get upgrade -yqq \
    && apt-get install -yqq --no-install-recommends ca-certificates \
    && echo "deb [trusted=yes] https://repository.dodeeric.be/apt/ /" > /etc/apt/sources.list.d/dodeeric.list \
    && apt-get update -qq \
    && apt-get install -yqq --no-install-recommends \
        pdf2htmlex \
        poppler-utils \
        bc \
        zip \
        file \
        fonts-dejavu-core \
        python3 \
        unzip \
        wget \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*

COPY pdf2epubEX /usr/local/bin/pdf2epubEX
RUN sed -i 's/\r$//' /usr/local/bin/pdf2epubEX \
    && chmod +x /usr/local/bin/pdf2epubEX

RUN mkdir /temp
WORKDIR /temp

CMD ["pdf2epubEX"]
