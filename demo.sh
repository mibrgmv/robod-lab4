#!/bin/sh
set -eu
cd "$(dirname "$0")"

if [ "$#" -eq 0 ]; then
    set -- data/products.marat data/weather.marat data/players.marat
fi

docker compose exec -T -w /opt/lab spark-master /opt/spark/bin/spark-submit \
    --class ru.itmo.lab4.App \
    --master spark://spark-master:7077 \
    --deploy-mode client \
    --driver-java-options "-Dfile.encoding=UTF-8 -Dlog4j.configurationFile=/opt/lab/log4j2.properties" \
    --executor-memory 512m \
    --conf spark.driver.host=spark-master \
    --conf spark.ui.showConsoleProgress=false \
    /opt/lab/target/marat.jar "$@"
