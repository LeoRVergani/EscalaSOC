package br.com.leorvergani.escalasoc.data.schedule

enum class WorkPatternType {
    SHIFT_6X1,
    BUSINESS_DAYS_FIXED,
    HYBRID_BUSINESS_DAYS,
    ON_CALL_ONLY,
    CUSTOM
}

enum class AssignmentType {
    WORK_SHIFT,
    BUSINESS_DAY,
    ON_CALL,
    OFF,
    VACATION,
    ABSENCE,
    HOLIDAY,
    NOTE_ONLY
}

enum class LocationMode {
    PRESENTIAL,
    REMOTE,
    HYBRID,
    NOT_APPLICABLE
}

enum class ScheduleSourceType {
    MANUAL_IMPORT,
    FIREBASE_DASHBOARD,
    DEMO,
    ONEDRIVE,
    DROPBOX
}

enum class SourceFileType {
    SCALE,
    ON_CALL,
    MEMBERS,
    OTHER
}

enum class ImportJobStatus {
    PENDING,
    PREVIEW_READY,
    PUBLISHED,
    FAILED,
    CANCELLED
}
