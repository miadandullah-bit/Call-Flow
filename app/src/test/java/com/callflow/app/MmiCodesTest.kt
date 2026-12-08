package com.callflow.app

import com.callflow.app.telephony.MmiCodes
import org.junit.Assert.assertEquals
import org.junit.Test

class MmiCodesTest {
    @Test fun disableAllCodeIsExact() {
        assertEquals("##002#", MmiCodes.DISABLE_ALL_FORWARDING)
        assertEquals("*#21#", MmiCodes.STATUS_QUERY)
    }
    @Test fun enableUnconditionalFormat() {
        assertEquals("**21*01712345678#", MmiCodes.enableUnconditional("01712 345 678"))
    }
}
