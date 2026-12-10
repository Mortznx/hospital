package com.morteza.hospital.dto;

import java.time.LocalDateTime;

/**
 * یک ردیف ترکیبی در فهرست «پرونده‌های پزشکی»: یا پرونده‌ی پزشک است یا گزارش بخش.
 */
public record RecordListItem(
        String type,
        Long id,
        LocalDateTime date,
        String actor,
        String summary) {

    public static final String TYPE_RECORD = "RECORD";
    public static final String TYPE_WARD_REPORT = "WARD_REPORT";

    public static RecordListItem record(Long id, LocalDateTime date, String actor, String summary) {
        return new RecordListItem(TYPE_RECORD, id, date, actor, summary);
    }

    public static RecordListItem wardReport(Long id, LocalDateTime date, String actor, String summary) {
        return new RecordListItem(TYPE_WARD_REPORT, id, date, actor, summary);
    }
}
