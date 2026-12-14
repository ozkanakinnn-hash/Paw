package com.example.domain.care

/** One pet's actual care snapshot; never synthesize medical status or sample entries. */
data class DashboardSnapshot(
    val day:Long,
    val today:List<CareOccurrence>,
    val statuses:Map<String,CareEntry>,
    val next:Map<CareKind,CareOccurrence>,
    val latestWeightKg:Double?
) {
    val completed:Int get()=today.count{statuses[it.key]?.status==CareStatus.DONE}

    companion object {
        private val tracked=setOf(CareKind.VACCINE,CareKind.MEDICATION,CareKind.VET)
        fun from(petId:String,plans:List<CarePlan>,entries:List<CareEntry>,now:Long):DashboardSnapshot {
            val day=CareSchedule.day(now)
            val ownPlans=plans.filter{it.petId==petId&&!it.archived}
            val ownEntries=entries.filter{it.petId==petId}
            val statuses=ownEntries.mapNotNull{e->e.slot?.let{it to e}}.toMap()
            val next=tracked.mapNotNull{kind->
                val occurrence=ownPlans.asSequence().filter{it.kind==kind}.mapNotNull{p->
                    val start=maxOf(day,p.startDay)
                    val end=minOf(start+366,p.endDay?:Long.MAX_VALUE)
                    if(end<start)null else CareSchedule.between(listOf(p),start,end).firstOrNull{it.key !in statuses}
                }.minByOrNull{it.at}
                occurrence?.let{kind to it}
            }.toMap()
            val weight=ownEntries.filter{it.kind==CareKind.WEIGHT&&it.status==CareStatus.DONE&&it.amount!=null&&it.unit=="kg"&&it.amount>0&&it.amount.isFinite()}.maxByOrNull{it.time}?.amount
            return DashboardSnapshot(day,CareSchedule.between(ownPlans,day,day),statuses,next,weight)
        }
    }
}
