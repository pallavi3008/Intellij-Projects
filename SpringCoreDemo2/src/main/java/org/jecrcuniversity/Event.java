package org.jecrcuniversity;

public class Event {

        private String eventName;
        private String venue;
        private String date;

        public Event(String eventName, String venue, String date) {
            this.eventName = eventName;
            this.venue = venue;
            this.date = date;
        }

        public String getEventName() {
            return eventName;
        }

        public String getVenue() {
            return venue;
        }

        public String getDate() {
            return date;
        }
    }

