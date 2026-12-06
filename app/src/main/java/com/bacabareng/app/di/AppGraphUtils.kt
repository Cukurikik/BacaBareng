package bacabareng.app.di

import android.content.Context
import bacabareng.core.metro.metroGraph

val Context.appGraph get() = metroGraph<AppGraph>()
