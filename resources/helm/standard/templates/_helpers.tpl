{{/* Resources are named after the release, so one chart serves every application. */}}
{{- define "standard.name" -}}
{{- .Release.Name | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{/* Part of the Deployment selector, which Kubernetes does not allow to change. */}}
{{- define "standard.selectorLabels" -}}
app: {{ include "standard.name" . }}
{{- end -}}

{{- define "standard.labels" -}}
{{ include "standard.selectorLabels" . }}
app.kubernetes.io/name: {{ include "standard.name" . }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" }}
{{- end -}}

{{- define "standard.image" -}}
{{- $repository := required "image.repository is required" .Values.image.repository -}}
{{- if .Values.image.digest -}}
{{- printf "%s@%s" $repository .Values.image.digest -}}
{{- else -}}
{{- printf "%s:%s" $repository (required "image.tag or image.digest is required" .Values.image.tag) -}}
{{- end -}}
{{- end -}}

{{- define "standard.serviceAccountName" -}}
{{- if .Values.serviceAccount.create -}}
{{- default (include "standard.name" .) .Values.serviceAccount.name -}}
{{- else -}}
{{- default "default" .Values.serviceAccount.name -}}
{{- end -}}
{{- end -}}
