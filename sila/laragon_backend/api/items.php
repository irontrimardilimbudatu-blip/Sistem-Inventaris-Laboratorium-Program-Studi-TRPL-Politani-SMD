<?php
require_once __DIR__ . '/../config.php';

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $stmt = $pdo->query("SELECT * FROM lab_items ORDER BY id ASC");
    respond(true, 'Data alat & bahan berhasil dimuat.', $stmt->fetchAll());
}

if ($method === 'POST') {
    $body = readJsonInput();
    $id = (int)($body['id'] ?? 0);
    $code = trim($body['code'] ?? '');
    $name = trim($body['name'] ?? '');
    $specification = trim($body['specification'] ?? '');
    $category = ($body['category'] ?? 'ALAT') === 'BAHAN' ? 'BAHAN' : 'ALAT';
    $unit = trim($body['unit'] ?? 'Unit');
    $totalStock = max(0, (int)($body['total_stock'] ?? 0));
    $availableStock = min($totalStock, max(0, (int)($body['available_stock'] ?? $totalStock)));
    $damagedCount = max(0, (int)($body['damaged_count'] ?? 0));
    $lostCount = max(0, (int)($body['lost_count'] ?? 0));
    $location = trim($body['location'] ?? 'Lab TRPL');
    $imageKey = trim($body['image_key'] ?? 'img_item_01');

    if ($code === '' || $name === '') {
        respond(false, 'Kode dan nama item wajib diisi.', null, 400);
    }

    if ($id > 0) {
        $stmt = $pdo->prepare("
            UPDATE lab_items
            SET code = ?, name = ?, specification = ?, category = ?, unit = ?,
                total_stock = ?, available_stock = ?, damaged_count = ?, lost_count = ?,
                location = ?, image_key = ?
            WHERE id = ?
        ");
        $stmt->execute([$code, $name, $specification, $category, $unit, $totalStock, $availableStock, $damagedCount, $lostCount, $location, $imageKey, $id]);
    } else {
        $stmt = $pdo->prepare("
            INSERT INTO lab_items (code, name, specification, category, unit, total_stock, available_stock, damaged_count, lost_count, location, image_key)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([$code, $name, $specification, $category, $unit, $totalStock, $availableStock, $damagedCount, $lostCount, $location, $imageKey]);
        $id = (int)$pdo->lastInsertId();
    }

    $fetch = $pdo->prepare("SELECT * FROM lab_items WHERE id = ? LIMIT 1");
    $fetch->execute([$id]);
    respond(true, "Data $name berhasil disimpan ke Laragon.", $fetch->fetch());
}

if ($method === 'DELETE') {
    $id = (int)($_GET['id'] ?? 0);
    if ($id <= 0) {
        respond(false, 'ID item tidak valid.', null, 400);
    }
    $stmt = $pdo->prepare("DELETE FROM lab_items WHERE id = ?");
    $stmt->execute([$id]);
    respond(true, 'Item dihapus dari Laragon.');
}

respond(false, 'Metode tidak didukung.', null, 405);
