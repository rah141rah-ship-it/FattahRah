# Owner Documents by Main Topic and Subtopic

## Scope

Version 0.19.0 adds owner-only document management at both levels of the legal taxonomy:

- Main topic: `topic:<main-topic-id>`
- Subtopic: `topic:<subtopic-id>`

The same `UserDocumentsScreen` is reused for both levels. The category key remains the stable topic ID, while the visible heading uses the topic title.

## Behaviour

- The main-topic management action is shown only when the taxonomy screen is built with `ownerMode=true`.
- The subtopic management action remains available after selecting a subtopic.
- Documents are filtered by their exact category key; a document attached to a main topic does not automatically appear under each child topic.
- Owner documents remain separate from the verified legal catalog and must not be presented as authoritative law merely because they are stored under a legal topic.
- The existing shared-folder manifest stores the category key, so restoring the manifest retains the main-topic/subtopic association.

## Security limitation

The owner-mode build flag and local passcode are a local access barrier, not strong identity verification. They do not prevent a technically capable user from modifying or rebuilding the APK. A production release that promises exclusive owner access needs a stronger device-bound credential or server-side authorization. Do not describe the current debug build as securely owner-exclusive.

## Verification still required

On a physical device, verify main-topic and subtopic upload, category isolation, edit, delete, manifest backup/restore, and recovery after reinstall. Also verify the selected shared folder remains accessible after Android revokes or changes document-provider permissions.
