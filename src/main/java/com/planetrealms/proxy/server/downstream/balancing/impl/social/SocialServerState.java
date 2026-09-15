package com.planetrealms.proxy.server.downstream.balancing.impl.social;

public enum SocialServerState {
    RESERVE, // Server is in reserve mode so it does not accept anyone at this time, but it is ready to start SEEDING at any time.
    SEEDING, // Server is seeding so it accepts new initial connections and wants to fill up to soft cap
    SOFT_CAP // Server is at soft cap so it only accepts players already online. No new initial connections.
}