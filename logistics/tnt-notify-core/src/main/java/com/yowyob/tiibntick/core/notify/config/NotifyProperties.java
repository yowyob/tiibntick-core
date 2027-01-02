package com.yowyob.tiibntick.core.notify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration of {@code tnt-notify-core} ({@code tnt.notify.*}). TiiBnTick delivers nothing itself:
 * provider credentials (SMTP, SMS, WhatsApp, Firebase) live in the Kernel notification engine, so only
 * the Kernel context and the outcome topics are configured here.
 *
 * @author Dilane PAFE
 * @author MANFOUO Braun
 */
@ConfigurationProperties(prefix = "tnt.notify")
public class NotifyProperties {

    private String kafkaTopicSent = com.yowyob.tiibntick.common.kafka.TntTopics.NOTIFY_NOTIFICATIONS_SENT;

    private String kafkaTopicFailed = com.yowyob.tiibntick.common.kafka.TntTopics.NOTIFY_NOTIFICATIONS_FAILED;

    private Kernel kernel = new Kernel();

    private Engine engine = new Engine();

    /**
     * Channels per kind of message ({@code INFO, IMPORTANT, CRITICAL, SECRET}), overriding the defaults of
     * {@code ChannelPlan}: {@code tnt.notify.channels.SECRET=IN_APP,WEBSOCKET,EMAIL}. Kernel channel names.
     */
    private java.util.Map<String, java.util.List<String>> channels = new java.util.HashMap<>();

    /**
     * Seconds during which the same message to the same person is sent once (Kafka redeliveries, two events for one
     * fact). {@code 0} turns it off. {@code tnt.notify.dedupe-seconds}.
     */
    private long dedupeSeconds = 30;

    public long getDedupeSeconds() {
        return dedupeSeconds;
    }

    public void setDedupeSeconds(long v) {
        this.dedupeSeconds = v;
    }

    public java.util.Map<String, java.util.List<String>> getChannels() {
        return channels;
    }

    public void setChannels(java.util.Map<String, java.util.List<String>> v) {
        this.channels = v;
    }

    public Engine getEngine() {
        return engine;
    }

    public void setEngine(Engine v) {
        this.engine = v;
    }

    public Kernel getKernel() {
        return kernel;
    }

    public void setKernel(Kernel v) {
        this.kernel = v;
    }

    public String getKafkaTopicSent() {
        return kafkaTopicSent;
    }

    public void setKafkaTopicSent(String v) {
        this.kafkaTopicSent = v;
    }

    public String getKafkaTopicFailed() {
        return kafkaTopicFailed;
    }

    public void setKafkaTopicFailed(String v) {
        this.kafkaTopicFailed = v;
    }

    /** The automatic sending system (outbox, rules, sobriety, retries); {@code tnt.notify.engine.*}. */
    public static class Engine {

        /** Turns the whole automatic sending system off: messages then go straight to the channels, as before. */
        private boolean enabled = true;

        /** Seconds between two passes of the worker that retries, releases, schedules and follows up. */
        private int pollSeconds = 10;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean v) {
            this.enabled = v;
        }

        public int getPollSeconds() {
            return pollSeconds;
        }

        public void setPollSeconds(int v) {
            this.pollSeconds = v;
        }
    }

    /** Kernel notification engine context. */
    public static class Kernel {

        /**
         * Tenant used when the caller has none (event consumers, system notifications). Must be a tenant
         * subscribed to the Kernel NOTIFICATION service.
         */
        private String defaultTenantId;

        /** Organization used when the caller has none; the Kernel rejects calls without one. */
        private String defaultOrganizationId;

        /**
         * Send {@code templateCode} + variables so the Kernel renders its registered template, and register
         * the TiiBnTick templates in the Kernel on first use. When false (default) only the body rendered for
         * the recipient, in their own language, is sent.
         */
        private boolean templatesEnabled = false;

        public String getDefaultTenantId() {
            return defaultTenantId;
        }

        public void setDefaultTenantId(String v) {
            this.defaultTenantId = v;
        }

        public String getDefaultOrganizationId() {
            return defaultOrganizationId;
        }

        public void setDefaultOrganizationId(String v) {
            this.defaultOrganizationId = v;
        }

        /**
         * D-428: how a message is handed to the Kernel. {@code platform-deliveries} is the route the Kernel gives a BACKEND
         * with no user behind it: the platform API key alone (no bearer), the recipient's space in {@code X-Tenant-Id}, no
         * organization; the Kernel accepts it only from a client id listed in its {@code iwm.notifications.platform-senders}
         * that holds the NOTIFICATION service, and signs such messages as its platform sender.
         * <ul>
         *   <li>{@code AUTO} (default): try that route; when the Kernel refuses it or does not have it (401/403/404/405) use {@code /deliveries} with the
         *       service account as before, and try the platform route again after {@link #platformSenderRetryAfter}. The day
         *       the Kernel lists the client, messages switch by themselves, with no restart;</li>
         *   <li>{@code ON}: only that route; {@code OFF}: only {@code /deliveries} with the service account.</li>
         * </ul>
         */
        private PlatformSenderMode platformSender = PlatformSenderMode.AUTO;

        /** In {@code AUTO}, how long a Kernel refusal of the platform route is remembered before it is tried again. */
        private java.time.Duration platformSenderRetryAfter = java.time.Duration.ofMinutes(5);

        public PlatformSenderMode getPlatformSender() {
            return platformSender;
        }

        public void setPlatformSender(PlatformSenderMode v) {
            this.platformSender = v == null ? PlatformSenderMode.AUTO : v;
        }

        public java.time.Duration getPlatformSenderRetryAfter() {
            return platformSenderRetryAfter;
        }

        public void setPlatformSenderRetryAfter(java.time.Duration v) {
            this.platformSenderRetryAfter = v == null ? java.time.Duration.ofMinutes(5) : v;
        }

        public enum PlatformSenderMode { OFF, AUTO, ON }

        public boolean isTemplatesEnabled() {
            return templatesEnabled;
        }

        public void setTemplatesEnabled(boolean v) {
            this.templatesEnabled = v;
        }
    }
}
