package com.morteza.hospital.dto;

/**
 * ظرفیت و اشغال تخت‌های یک بخش برای پنل داشبورد.
 *
 * @param occupancyPercent درصد اشغال فعلی (۰ تا ۱۰۰)
 * @param yesterdayPercent درصد اشغال در ابتدای امروز (= پایان دیروز)؛ null یعنی تخت فعالی برای سنجش نیست
 */
public record BedOccupancyDTO(
        Long departmentId,
        String departmentName,
        long totalBeds,
        long occupiedBeds,
        long availableBeds,
        long maintenanceBeds,
        int occupancyPercent,
        Integer yesterdayPercent) {

    /** تغییر نسبت به دیروز بر حسب واحد درصد (مثبت = پرتر از دیروز)؛ null اگر مبنا نباشد. */
    public Integer getDeltaPoints() {
        return yesterdayPercent == null ? null : occupancyPercent - yesterdayPercent;
    }

    /** متن آماده‌ی نمایش تغییر وضعیت، مثلاً +4% یا -2% یا 0%. */
    public String getDeltaText() {
        Integer delta = getDeltaPoints();
        if (delta == null) {
            return null;
        }
        return (delta > 0 ? "+" : "") + delta + "%";
    }
}
