<?php
require_once __DIR__ . '/../config.php';

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $stmt = $pdo->query("SELECT * FROM loan_transactions ORDER BY created_at_millis DESC");
    respond(true, 'Riwayat transaksi berhasil dimuat.', $stmt->fetchAll());
}

if ($method === 'POST') {
    $body = readJsonInput();
    $action = $body['action'] ?? '';
    $now = (int)round(microtime(true) * 1000);

    try {
        $pdo->beginTransaction();

        if ($action === 'submit') {
            $itemId = (int)($body['item_id'] ?? 0);
            $quantity = (int)($body['quantity'] ?? 0);
            $purpose = trim($body['purpose'] ?? '');
            $borrowDate = (int)($body['borrow_date_millis'] ?? $now);
            $expectedReturn = isset($body['expected_return_date_millis']) ? (int)$body['expected_return_date_millis'] : null;

            if ($quantity <= 0 || $purpose === '') {
                $pdo->rollBack();
                respond(false, 'Jumlah dan keperluan peminjaman wajib diisi.', null, 400);
            }

            $itemStmt = $pdo->prepare("SELECT * FROM lab_items WHERE id = ? FOR UPDATE");
            $itemStmt->execute([$itemId]);
            $item = $itemStmt->fetch();
            if (!$item) {
                $pdo->rollBack();
                respond(false, 'Alat/bahan tidak ditemukan.', null, 404);
            }
            if ((int)$item['available_stock'] < $quantity) {
                $pdo->rollBack();
                respond(false, 'Stok tersedia tidak mencukupi.', null, 409);
            }

            $count = (int)$pdo->query("SELECT COUNT(*) FROM loan_transactions")->fetchColumn();
            $code = sprintf('PJM-2026-%03d', $count + 1);

            $ins = $pdo->prepare("
                INSERT INTO loan_transactions (
                    transaction_code, item_id, item_code, item_name, item_category, item_unit,
                    borrower_uid, borrower_email, borrower_name, borrower_identity, borrower_role,
                    quantity, borrow_date_millis, expected_return_date_millis, purpose, status, created_at_millis
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'MENUNGGU_VERIFIKASI', ?)
            ");
            $ins->execute([
                $code, $item['id'], $item['code'], $item['name'], $item['category'], $item['unit'],
                $body['borrower_uid'] ?? '', $body['borrower_email'] ?? '', $body['borrower_name'] ?? '',
                $body['borrower_identity'] ?? '-', $body['borrower_role'] ?? 'MAHASISWA',
                $quantity, $borrowDate, $item['category'] === 'ALAT' ? $expectedReturn : null, $purpose, $now
            ]);
            $txId = (int)$pdo->lastInsertId();
            $pdo->commit();

            $fetch = $pdo->prepare("SELECT * FROM loan_transactions WHERE id = ?");
            $fetch->execute([$txId]);
            respond(true, "Pengajuan $code tersimpan di Laragon.", $fetch->fetch());
        }

        if ($action === 'approve') {
            $txId = (int)($body['transaction_id'] ?? 0);
            $laboranName = trim($body['actor_name'] ?? 'Laboran');

            $txStmt = $pdo->prepare("SELECT * FROM loan_transactions WHERE id = ? FOR UPDATE");
            $txStmt->execute([$txId]);
            $tx = $txStmt->fetch();
            if (!$tx || $tx['status'] !== 'MENUNGGU_VERIFIKASI') {
                $pdo->rollBack();
                respond(false, 'Pengajuan tidak valid untuk disetujui.', null, 409);
            }

            $itemStmt = $pdo->prepare("SELECT available_stock FROM lab_items WHERE id = ? FOR UPDATE");
            $itemStmt->execute([$tx['item_id']]);
            $avail = (int)$itemStmt->fetchColumn();
            if ($avail < (int)$tx['quantity']) {
                $pdo->rollBack();
                respond(false, 'Stok saat ini tidak mencukupi.', null, 409);
            }

            $upd = $pdo->prepare("UPDATE loan_transactions SET status = 'DISETUJUI', verified_by = ?, verified_at_millis = ? WHERE id = ?");
            $upd->execute([$laboranName, $now, $txId]);
            $pdo->commit();
            respond(true, 'Pengajuan disetujui.');
        }

        if ($action === 'reject') {
            $txId = (int)($body['transaction_id'] ?? 0);
            $laboranName = trim($body['actor_name'] ?? 'Laboran');
            $reason = trim($body['reason'] ?? '');
            if ($reason === '') {
                $pdo->rollBack();
                respond(false, 'Alasan penolakan wajib diisi.', null, 400);
            }

            $upd = $pdo->prepare("UPDATE loan_transactions SET status = 'DITOLAK', rejection_reason = ?, verified_by = ?, verified_at_millis = ? WHERE id = ? AND status = 'MENUNGGU_VERIFIKASI'");
            $upd->execute([$reason, $laboranName, $now, $txId]);
            $pdo->commit();
            respond(true, 'Pengajuan ditolak.');
        }

        if ($action === 'pickup') {
            $txId = (int)($body['transaction_id'] ?? 0);
            $laboranName = trim($body['actor_name'] ?? 'Laboran');

            $txStmt = $pdo->prepare("SELECT * FROM loan_transactions WHERE id = ? FOR UPDATE");
            $txStmt->execute([$txId]);
            $tx = $txStmt->fetch();
            if (!$tx || $tx['status'] !== 'DISETUJUI') {
                $pdo->rollBack();
                respond(false, 'Status transaksi belum disetujui.', null, 409);
            }

            $qty = (int)$tx['quantity'];
            if ($tx['item_category'] === 'BAHAN') {
                $pdo->prepare("UPDATE lab_items SET total_stock = GREATEST(0, total_stock - ?), available_stock = GREATEST(0, available_stock - ?) WHERE id = ?")
                    ->execute([$qty, $qty, $tx['item_id']]);
                $pdo->prepare("UPDATE loan_transactions SET status = 'SELESAI', picked_up_recorded_by = ?, picked_up_at_millis = ?, actual_return_date_millis = ?, return_condition = 'HABIS_PAKAI', condition_note = ?, inspected_by = ? WHERE id = ?")
                    ->execute([$laboranName, $now, $now, "Bahan habis pakai digunakan ($qty {$tx['item_unit']}), stok otomatis berkurang.", $laboranName, $txId]);
            } else {
                $pdo->prepare("UPDATE lab_items SET available_stock = GREATEST(0, available_stock - ?) WHERE id = ?")
                    ->execute([$qty, $tx['item_id']]);
                $pdo->prepare("UPDATE loan_transactions SET status = 'DIGUNAKAN', picked_up_recorded_by = ?, picked_up_at_millis = ? WHERE id = ?")
                    ->execute([$laboranName, $now, $txId]);
            }

            $pdo->commit();
            respond(true, 'Pengambilan item berhasil dicatat.');
        }

        if ($action === 'return_alat') {
            $txId = (int)($body['transaction_id'] ?? 0);
            $laboranName = trim($body['actor_name'] ?? 'Laboran');
            $condition = $body['return_condition'] ?? 'BAIK';
            $note = trim($body['condition_note'] ?? '');

            $txStmt = $pdo->prepare("SELECT * FROM loan_transactions WHERE id = ? FOR UPDATE");
            $txStmt->execute([$txId]);
            $tx = $txStmt->fetch();
            if (!$tx || $tx['status'] !== 'DIGUNAKAN' || $tx['item_category'] !== 'ALAT') {
                $pdo->rollBack();
                respond(false, 'Transaksi pengembalian alat tidak valid.', null, 409);
            }

            $qty = (int)$tx['quantity'];
            if ($condition === 'BAIK') {
                $pdo->prepare("UPDATE lab_items SET available_stock = LEAST(total_stock, available_stock + ?) WHERE id = ?")
                    ->execute([$qty, $tx['item_id']]);
                if ($note === '') $note = 'Alat dikembalikan dalam kondisi baik.';
            } elseif ($condition === 'RUSAK') {
                $pdo->prepare("UPDATE lab_items SET damaged_count = damaged_count + ? WHERE id = ?")
                    ->execute([$qty, $tx['item_id']]);
            } elseif ($condition === 'HILANG') {
                $pdo->prepare("UPDATE lab_items SET lost_count = lost_count + ? WHERE id = ?")
                    ->execute([$qty, $tx['item_id']]);
            }

            $pdo->prepare("UPDATE loan_transactions SET status = 'SELESAI', actual_return_date_millis = ?, return_condition = ?, condition_note = ?, inspected_by = ? WHERE id = ?")
                ->execute([$now, $condition, $note, $laboranName, $txId]);

            $pdo->commit();
            respond(true, 'Pengembalian alat berhasil dicatat.');
        }

        $pdo->rollBack();
        respond(false, 'Aksi tidak dikenal.', null, 400);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        respond(false, 'Kesalahan server Laragon: ' . $e->getMessage(), null, 500);
    }
}

respond(false, 'Metode tidak didukung.', null, 405);
