package com.stocktrading;

import com.stocktrading.service.SimulationRunner;

/**
    APPLICATION ENTRY POINT
 **/

public class Main {
    public static void main(String[] args) throws Exception {
        new SimulationRunner().run();
    }
}