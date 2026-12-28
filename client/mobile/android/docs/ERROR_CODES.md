# User-facing support references

Use a code only when it helps diagnose a failure the user cannot resolve through
normal product actions. Product copy stays generic; technical details belong here.
Keep existing codes stable and do not reuse them for a different condition.

| Code | Condition | Maintainer action |
| --- | --- | --- |
| SE001 | Invitation sharing is unavailable because the build's API origin is not configured for HTTPS. | Verify `API_BASE_URL` for the build and follow the [Atlas invitation setup guide](../../../../backend/docs/INVITATIONS.md). Link creation remains disabled; no insecure fallback is enabled. |

Expired/revoked invitations, invalid links, group capacity, profile access and
ordinary input validation retain actionable messages without support codes.
The source for SE001 is the non-translatable `error_code_invite_configuration`
Android resource. This reference identifies a configuration condition, not an
HTTP status or a unique incident.
