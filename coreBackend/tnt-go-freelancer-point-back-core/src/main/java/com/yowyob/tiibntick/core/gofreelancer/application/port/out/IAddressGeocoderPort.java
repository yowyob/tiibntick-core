package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import reactor.core.publisher.Mono;

/**
 * Géocodage d'une adresse saisie par une personne connectée (recherche d'adresses des formulaires).
 * Implémenté avec Yowyob Location &amp; Maps (D-226, D-235) : aucun service de cartes public, aucune coordonnée inventée.
 */
public interface IAddressGeocoderPort {

    /** {@code [latitude, longitude]} de la meilleure correspondance ; vide si MAAS ne connaît pas l'adresse. */
    Mono<double[]> geocode(String address);
}
