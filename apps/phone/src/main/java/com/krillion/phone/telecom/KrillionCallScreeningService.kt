package com.krillion.phone.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.model.CallBlockerEngine

/**
 * Triagem automática de chamadas recebidas (`ROLE_CALL_SCREENING`) usando as regras locais de bloqueio.
 */
class KrillionCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val repo = PhoneRepository(applicationContext)
        val db = repo.database.value
        val match = CallBlockerEngine.findMatchingRule(
            number = number,
            rules = db.blockRules,
            blockUnknownNumbers = db.blockUnknownNumbers,
        )
        val response = CallResponse.Builder()
        if (match != null) {
            response
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
        } else {
            response
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
        }
        respondToCall(callDetails, response.build())
    }
}
