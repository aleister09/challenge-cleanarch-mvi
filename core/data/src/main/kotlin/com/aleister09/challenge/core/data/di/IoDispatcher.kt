package com.aleister09.challenge.core.data.di

import javax.inject.Qualifier

/** The dispatcher for slow work, such as reading files or checking passwords. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
