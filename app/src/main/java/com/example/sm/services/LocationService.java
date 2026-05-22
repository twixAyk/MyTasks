package com.example.sm.services;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class LocationService {

    private final Context context;

    public LocationService(Context context) {
        this.context = context.getApplicationContext();
    }

    public Location getBestLocation() {
        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            return null;
        }

        Location gps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        Location network = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if (gps == null) {
            return network;
        }
        if (network == null) {
            return gps;
        }
        return gps.getTime() >= network.getTime() ? gps : network;
    }

    public String resolveCityName(double latitude, double longitude, String fallback) throws IOException {
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
        List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
        if (addresses == null || addresses.isEmpty()) {
            return fallback;
        }

        Address address = addresses.get(0);
        if (address.getLocality() != null && !address.getLocality().isEmpty()) {
            return address.getLocality();
        }
        if (address.getSubAdminArea() != null && !address.getSubAdminArea().isEmpty()) {
            return address.getSubAdminArea();
        }
        if (address.getAdminArea() != null && !address.getAdminArea().isEmpty()) {
            return address.getAdminArea();
        }
        return fallback;
    }
}
