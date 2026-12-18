<?php
require_once __DIR__ . '/../config.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    respond(false, 'Metode harus POST.', null, 405);
}

$body = readJsonInput();
$action = trim($body['action'] ?? 'login');
$campusName = trim($body['campus_name'] ?? '');
$username = trim($body['username'] ?? '');
$password = (string)($body['password'] ?? '');

if ($campusName === '' || $username === '' || $password === '') {
    respond(false, 'Nama kampus, username, dan password wajib diisi.', null, 400);
}

if ($action === 'register') {
    $fullName = trim($body['full_name'] ?? '');
    $identityNumber = trim($body['identity_number'] ?? $username);
    $email = trim($body['email'] ?? '');
    $role = trim($body['role'] ?? 'MAHASISWA');

    if ($fullName === '') {
        respond(false, 'Nama lengkap wajib diisi.', null, 400);
    }
    if ($email === '') {
        $slug = preg_replace('/[^a-z0-9]/', '', strtolower($username)) ?: 'user';
        $email = $slug . '@kampus.trpl.ac.id';
    }

    $allowedRoles = ['MAHASISWA', 'DOSEN', 'LABORAN', 'ADMIN'];
    if (!in_array($role, $allowedRoles, true)) {
        $role = 'MAHASISWA';
    }

    $dup = $pdo->prepare("SELECT id FROM users WHERE LOWER(campus_name) = LOWER(?) AND LOWER(username) = LOWER(?) LIMIT 1");
    $dup->execute([$campusName, $username]);
    if ($dup->fetch()) {
        respond(false, 'Username tersebut sudah terdaftar di kampus ini.', null, 409);
    }

    $uid = 'campus_' . substr(hash('sha256', strtolower($campusName . '|' . $username)), 0, 16);
    $hash = password_hash($password, PASSWORD_DEFAULT);

    $ins = $pdo->prepare("
        INSERT INTO users (google_uid, email, full_name, identity_number, role, campus_name, username, password_hash)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
            full_name = VALUES(full_name),
            identity_number = VALUES(identity_number),
            role = VALUES(role),
            password_hash = VALUES(password_hash)
    ");
    $ins->execute([$uid, $email, $fullName, $identityNumber, $role, $campusName, $username, $hash]);

    $fetch = $pdo->prepare("SELECT id, google_uid, email, full_name, identity_number, role, campus_name, username, photo_url, department FROM users WHERE google_uid = ? LIMIT 1");
    $fetch->execute([$uid]);
    respond(true, 'Akun kampus berhasil didaftarkan di Laragon.', $fetch->fetch());
}

if ($action === 'login') {
    $stmt = $pdo->prepare("
        SELECT * FROM users
        WHERE LOWER(TRIM(campus_name)) = LOWER(TRIM(?))
          AND (
            LOWER(TRIM(username)) = LOWER(TRIM(?))
            OR LOWER(TRIM(identity_number)) = LOWER(TRIM(?))
            OR LOWER(TRIM(email)) = LOWER(TRIM(?))
          )
        LIMIT 1
    ");
    $stmt->execute([$campusName, $username, $username, $username]);
    $user = $stmt->fetch();

    if (!$user || empty($user['password_hash'])) {
        respond(false, 'Akun kampus tidak ditemukan. Periksa nama kampus & username.', null, 401);
    }

    $storedHash = $user['password_hash'];
    $shaInput = hash('sha256', $password);
    $valid = password_verify($password, $storedHash) || hash_equals($storedHash, $shaInput);

    if (!$valid) {
        respond(false, 'Password yang Anda masukkan salah.', null, 401);
    }

    unset($user['password_hash']);
    respond(true, 'Login akun kampus berhasil.', $user);
}

respond(false, 'Aksi tidak dikenal.', null, 400);
