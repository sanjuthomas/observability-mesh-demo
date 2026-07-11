-- Petstore OpenSLO catalog seed (Postgres initdb — first volume create only).
-- metricSourceRef "prometheus" must match OBSERVABILITY_MESH_SLO_PROVISIONER_DATASOURCE_NAMES.

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLI/petstore-http-success',
  1, false, 'openslo/v1', 'SLI', 'petstore-http-success',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLI",
    "metadata": {
      "name": "petstore-http-success",
      "displayName": "Petstore HTTP success"
    },
    "spec": {
      "description": "Ratio of HTTP requests that succeed (non-5xx).",
      "ratioMetric": {
        "good": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_count{application=\"petstore-service\",status!~\"5..\"}[5m]))"
            }
          }
        },
        "total": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_count{application=\"petstore-service\"}[5m]))"
            }
          }
        }
      }
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLO/petstore-http-success-30d',
  1, false, 'openslo/v1', 'SLO', 'petstore-http-success-30d',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLO",
    "metadata": {
      "name": "petstore-http-success-30d",
      "displayName": "Petstore HTTP success (30-day rolling)"
    },
    "spec": {
      "service": "petstore",
      "description": "99.99% of HTTP requests succeed (non-5xx) over a 30-day rolling window.",
      "indicatorRef": "petstore-http-success",
      "timeWindow": [{ "duration": "30d", "isRolling": true }],
      "budgetingMethod": "Occurrences",
      "objectives": [{ "displayName": "Success target", "target": 0.9999 }]
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLI/petstore-mutating-latency-50ms',
  1, false, 'openslo/v1', 'SLI', 'petstore-mutating-latency-50ms',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLI",
    "metadata": {
      "name": "petstore-mutating-latency-50ms",
      "displayName": "Petstore mutating latency under 50ms"
    },
    "spec": {
      "description": "Ratio of POST, PUT, and DELETE requests completed within 50ms.",
      "ratioMetric": {
        "good": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_bucket{application=\"petstore-service\",method=~\"POST|PUT|DELETE\",le=\"0.05\"}[5m]))"
            }
          }
        },
        "total": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_count{application=\"petstore-service\",method=~\"POST|PUT|DELETE\"}[5m]))"
            }
          }
        }
      }
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLO/petstore-mutating-latency-50ms-30d',
  1, false, 'openslo/v1', 'SLO', 'petstore-mutating-latency-50ms-30d',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLO",
    "metadata": {
      "name": "petstore-mutating-latency-50ms-30d",
      "displayName": "Petstore mutating latency ≤50ms (30-day rolling)"
    },
    "spec": {
      "service": "petstore",
      "description": "99.99% of POST, PUT, and DELETE requests complete within 50ms over a 30-day rolling window.",
      "indicatorRef": "petstore-mutating-latency-50ms",
      "timeWindow": [{ "duration": "30d", "isRolling": true }],
      "budgetingMethod": "Occurrences",
      "objectives": [{ "displayName": "Latency target", "target": 0.9999 }]
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLI/petstore-get-latency-25ms',
  1, false, 'openslo/v1', 'SLI', 'petstore-get-latency-25ms',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLI",
    "metadata": {
      "name": "petstore-get-latency-25ms",
      "displayName": "Petstore GET latency under 25ms"
    },
    "spec": {
      "description": "Ratio of GET requests completed within 25ms.",
      "ratioMetric": {
        "good": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_bucket{application=\"petstore-service\",method=\"GET\",le=\"0.025\"}[5m]))"
            }
          }
        },
        "total": {
          "metricSource": {
            "metricSourceRef": "prometheus",
            "spec": {
              "query": "sum(increase(http_server_requests_seconds_count{application=\"petstore-service\",method=\"GET\"}[5m]))"
            }
          }
        }
      }
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;

INSERT INTO service_level_objectives (
  logical_key, version, stale, api_version, kind, name, content, created_by, created_at
) VALUES (
  'openslo/v1/SLO/petstore-get-latency-25ms-30d',
  1, false, 'openslo/v1', 'SLO', 'petstore-get-latency-25ms-30d',
  '{
    "apiVersion": "openslo/v1",
    "kind": "SLO",
    "metadata": {
      "name": "petstore-get-latency-25ms-30d",
      "displayName": "Petstore GET latency ≤25ms (30-day rolling)"
    },
    "spec": {
      "service": "petstore",
      "description": "99.99% of GET requests complete within 25ms over a 30-day rolling window.",
      "indicatorRef": "petstore-get-latency-25ms",
      "timeWindow": [{ "duration": "30d", "isRolling": true }],
      "budgetingMethod": "Occurrences",
      "objectives": [{ "displayName": "Latency target", "target": 0.9999 }]
    }
  }'::jsonb,
  'seed', TIMESTAMPTZ '2026-07-10T00:00:00Z'
) ON CONFLICT (logical_key, version) DO NOTHING;
