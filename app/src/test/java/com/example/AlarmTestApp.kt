package com.example

import android.app.Application

/**
 * تطبيق تست فاضي من غير TarteeliApp.onCreate.
 *
 * سبب وجوده: TarteeliApp.onCreate بينادي AlarmKeepAlive.rearmSoon اللي بيشغّل ثريد خلفي
 * بيعيد جدولة كل المنبهات (الأذان والإقامة والأذكار...). الثريد ده بيحجز منبهات زيادة في
 * AlarmManager وبيعدّل المواعيد في نفس الوقت اللي التست بيجهّز فيه حالته — فالنتيجة كانت
 * تستات بتفشل مرة وتعدّي مرة (race) من غير أي عيب في التطبيق.
 * التستات دي بتختبر المنبهات نفسها، فمش محتاجة إعادة الجدولة التلقائية.
 */
class AlarmTestApp : Application()
