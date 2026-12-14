package com.javiermediavillavegas.loanapp

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.AppenderBase
import java.util.concurrent.CopyOnWriteArrayList
import org.slf4j.LoggerFactory

/**
 * What one class logs while a unit test runs, as `LEVEL message`. Only the lines of the thread that created it, so
 * tests running in parallel do not see each other's. The test class has to be `@Isolated`: a Spring context that
 * starts in parallel reconfigures the logging system, which would drop the capture.
 */
class LogCapture(loggerClass: Class<*>) : AutoCloseable {

    private val events = CopyOnWriteArrayList<ILoggingEvent>()
    private val thread = Thread.currentThread().name
    private val logger = LoggerFactory.getLogger(loggerClass) as Logger
    private val appender = object : AppenderBase<ILoggingEvent>() {
        override fun append(event: ILoggingEvent) {
            events.add(event)
        }
    }

    init {
        appender.start()
        logger.addAppender(appender)
    }

    fun lines(): List<String> = events.filter { it.threadName == thread }.map { "${it.level} ${it.formattedMessage}" }

    override fun close() {
        logger.detachAppender(appender)
        appender.stop()
    }
}
