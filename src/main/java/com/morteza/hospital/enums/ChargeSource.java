package com.morteza.hospital.enums;


public enum ChargeSource {

    /** ورودیِ دستی توسط حسابدار */
    MANUAL,

    /** ویزیت نوبت (هنگام ثبت نوبت) */
    APPOINTMENT,

    /** پایه‌ی بستری (هنگام بستری کردن بیمار) */
    ADMISSION,

    /** اقامت شبانه‌ی بستری؛ با هر بار مشاهده‌ی صورت‌حساب بازمحاسبه می‌شود */
    INPATIENT_DAYS,

    /** داروهای نسخه‌ی تجویزشده؛ قیمت لحظه‌ی تجویز قفل می‌شود */
    PRESCRIPTION,

    EQUIPMENT
}