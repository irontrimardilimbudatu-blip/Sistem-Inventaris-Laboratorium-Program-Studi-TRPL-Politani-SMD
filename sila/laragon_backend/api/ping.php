<?php
require_once __DIR__ . '/../config.php';

respond(true, 'Server Laragon LabTRPL aktif dan terhubung ke MySQL.', [
    'database' => 'db_lab_trpl',
    'timestamp' => time() * 1000
]);
