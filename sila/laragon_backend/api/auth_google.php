<?php
require_once __DIR__ . '/../config.php';

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $uid = $_GET['google_uid'] ?? '';
    if ($uid === '') {
        $stmt = $pdo->query("SELECT id, google_uid, email, full_name, identity_number, role, campus_name, username, photo_url, department FROM users ORDER BY id ASC");
        respond(true, 'Daftar pengguna dimuat.', $stmt->fetchAll());
    }
    $stmt = $pdo->prepare("SELECT id, google_uid, email, full_name, identity_number, role, campus_name, username, photo_url, department FROM users WHERE google_uid = ? LIMIT 1");
    $stmt->execute([$uid]);
    $user = $stmt->fetch();
    if (!$user) {
        respond(false, 'Pengguna belum terdaftar.', null, 404);
    }
    respond(true, 'Profil pengguna ditemukan.', $user);
}

if ($method === 'POST') {
    $body = readJsonInput();
    $googleUid = trim($body['google_uid'] ?? '');
    $email = trim($body['email'] ?? '');
    $fullName = trim($body['full_name'] ?? '');
    $identityNumber = trim($body['identity_number'] ?? '-');
    $role = trim($body['role'] ?? 'MAHASISWA');
    $campusName = trim($body['campus_name'] ?? 'Politeknik Pertanian Negeri Samarinda');
    $photoUrl = $body['photo_url'] ?? null;

    if ($googleUid === '' || $email === '' || $fullName === '') {
        respond(false, 'google_uid, email, dan full_name wajib diisi.', null, 400);
    }
    if ($campusName === '') {
        $campusName = 'Politeknik Pertanian Negeri Samarinda';
    }

    $allowedRoles = ['MAHASISWA', 'DOSEN', 'LABORAN', 'ADMIN'];
    if (!in_array($role, $allowedRoles, true)) {
        $role = 'MAHASISWA';
    }

    $stmt = $pdo->prepare("
        INSERT INTO users (google_uid, email, full_name, identity_number, role, campus_name, photo_url)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
            email = VALUES(email),
            full_name = VALUES(full_name),
            identity_number = VALUES(identity_number),
            role = VALUES(role),
            campus_name = VALUES(campus_name),
            photo_url = VALUES(photo_url)
    ");
    $stmt->execute([$googleUid, $email, $fullName, $identityNumber, $role, $campusName, $photoUrl]);

    $fetch = $pdo->prepare("SELECT id, google_uid, email, full_name, identity_number, role, campus_name, username, photo_url, department FROM users WHERE google_uid = ? LIMIT 1");
    $fetch->execute([$googleUid]);
    respond(true, 'Profil berhasil disinkronkan ke Laragon.', $fetch->fetch());
}

respond(false, 'Metode tidak didukung.', null, 405);
