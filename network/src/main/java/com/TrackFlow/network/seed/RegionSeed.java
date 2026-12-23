package com.TrackFlow.network.seed;

import java.util.List;

/** Shape of data/network.json. */
record RegionSeed(String code, String nameFr, String nameAr, List<CitySeed> cities) {

    record CitySeed(String code, String nameFr, String nameAr, double latitude, double longitude,
                    List<AgencySeed> agencies) {
    }

    record AgencySeed(String code, String name, String address, String phone) {
    }
}
