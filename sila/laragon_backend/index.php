<?php
require_once __DIR__ . '/config.php';
header('Content-Type: text/html; charset=utf-8');
date_default_timezone_set('Asia/Makassar');

function h($v): string { return htmlspecialchars((string)$v, ENT_QUOTES, 'UTF-8'); }
function tgl($ms): string { return $ms ? date('d M Y', (int)($ms / 1000)) : '-'; }

// Query JOIN: loan_transactions + lab_items + users
$sqlJoin = "SELECT t.transaction_code, u.full_name AS peminjam, u.identity_number AS nim,
       i.name AS nama_alat, i.location AS lokasi,
       t.quantity, t.status, t.borrow_date_millis
FROM loan_transactions t
JOIN lab_items i ON t.item_id = i.id
LEFT JOIN users u ON t.borrower_uid = u.google_uid
ORDER BY t.created_at_millis DESC";

$loans = $pdo->query($sqlJoin)->fetchAll();
$items = $pdo->query("SELECT code, name, category, location, total_stock, available_stock FROM lab_items ORDER BY id")->fetchAll();
$count = [];
foreach (['users', 'lab_items', 'loan_transactions'] as $tb) {
    $count[$tb] = (int)$pdo->query("SELECT COUNT(*) FROM $tb")->fetchColumn();
}
?>
<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Lab TRPL – Peminjaman Alat dan Bahan</title>
<style>
:root{--ink:#1d2a24;--muted:#5d6b64;--bg:#f2f5f2;--card:#fff;--line:#d3dbd5;--accent:#1c5a3e;--code:#16231d}
*{box-sizing:border-box}
body{margin:0;background:var(--bg);color:var(--ink);font:16px/1.55 "Plus Jakarta Sans",system-ui,sans-serif}
header{background:var(--accent);color:#fff;padding:32px 20px}
.wrap{max-width:1040px;margin:0 auto;padding:0 20px}
header .wrap{padding:0}
h1{margin:0 0 4px;font-size:1.7rem;letter-spacing:-.01em}
header p{margin:0;opacity:.85}
.stats{display:flex;gap:28px;margin-top:18px;flex-wrap:wrap}
.stats b{font-size:1.5rem;display:block;line-height:1.1}
.stats span{font-size:.85rem;opacity:.85}
main{padding:28px 0 48px}
section{margin-bottom:36px}
h2{font-size:1.2rem;margin:0 0 4px}
.note{color:var(--muted);margin:0 0 12px;font-size:.92rem}
pre{background:var(--code);color:#d9efe2;padding:16px;border-radius:6px;overflow-x:auto;font:13px/1.55 ui-monospace,Consolas,monospace;margin:0 0 14px}
.tbl{overflow-x:auto;background:var(--card);border:1px solid var(--line);border-radius:6px}
table{border-collapse:collapse;width:100%;font-size:.92rem}
th,td{padding:10px 12px;text-align:left;border-bottom:1px solid var(--line);white-space:nowrap}
th{background:#e8eee9;font-weight:600}
tr:last-child td{border-bottom:0}
.badge{padding:2px 9px;border-radius:99px;font-size:.78rem;font-weight:600}
.MENUNGGU_VERIFIKASI{background:#fff1c9;color:#7a5600}
.DISETUJUI,.DIGUNAKAN{background:#d8ecff;color:#124a7a}
.SELESAI{background:#d4efdf;color:#17603a}
.DITOLAK{background:#fadbd8;color:#8a1f17}
ul.rel{margin:0;padding-left:20px}
</style>
</head>
<body>
<header><div class="wrap">
  <h1>Lab TRPL – Peminjaman Alat dan Bahan</h1>
  <p>Politeknik Pertanian Negeri Samarinda · Database <code>db_lab_trpl</code> terhubung</p>
  <div class="stats">
    <div><b><?= $count['users'] ?></b><span>pengguna (users)</span></div>
    <div><b><?= $count['lab_items'] ?></b><span>item katalog (lab_items)</span></div>
    <div><b><?= $count['loan_transactions'] ?></b><span>transaksi (loan_transactions)</span></div>
  </div>
</div></header>

<main><div class="wrap">

<section>
  <h2>Daftar peminjaman (hasil JOIN 3 tabel)</h2>
  <p class="note">Query di bawah ini yang dijalankan untuk membuat tabel berikutnya.</p>
  <pre><?= h($sqlJoin) ?></pre>
  <div class="tbl"><table>
    <tr><th>Kode</th><th>Peminjam</th><th>NIM/NIP</th><th>Alat/Bahan</th><th>Lokasi</th><th>Jumlah</th><th>Tanggal pinjam</th><th>Status</th></tr>
    <?php foreach ($loans as $r): ?>
    <tr>
      <td><?= h($r['transaction_code']) ?></td>
      <td><?= h($r['peminjam'] ?? '(akun tidak ditemukan)') ?></td>
      <td><?= h($r['nim'] ?? '-') ?></td>
      <td><?= h($r['nama_alat']) ?></td>
      <td><?= h($r['lokasi']) ?></td>
      <td><?= h($r['quantity']) ?></td>
      <td><?= tgl($r['borrow_date_millis']) ?></td>
      <td><span class="badge <?= h($r['status']) ?>"><?= h(str_replace('_', ' ', $r['status'])) ?></span></td>
    </tr>
    <?php endforeach; ?>
    <?php if (!$loans): ?><tr><td colspan="8">Belum ada transaksi. Impor ulang database_lab_trpl.sql.</td></tr><?php endif; ?>
  </table></div>
</section>

<section>
  <h2>Relasi antar tabel</h2>
  <ul class="rel">
    <li><b>loan_transactions.item_id → lab_items.id</b> (foreign key): setiap peminjaman mengacu pada satu item katalog.</li>
    <li><b>loan_transactions.borrower_uid → users.google_uid</b> (relasi logis, diberi index): setiap peminjaman dimiliki satu pengguna.</li>
  </ul>
</section>

<section>
  <h2>Katalog alat dan bahan</h2>
  <p class="note">Data dari tabel <code>lab_items</code>.</p>
  <div class="tbl"><table>
    <tr><th>Kode</th><th>Nama</th><th>Kategori</th><th>Lokasi</th><th>Stok tersedia</th><th>Total</th></tr>
    <?php foreach ($items as $it): ?>
    <tr>
      <td><?= h($it['code']) ?></td><td><?= h($it['name']) ?></td><td><?= h($it['category']) ?></td>
      <td><?= h($it['location']) ?></td><td><?= h($it['available_stock']) ?></td><td><?= h($it['total_stock']) ?></td>
    </tr>
    <?php endforeach; ?>
  </table></div>
</section>

</div></main>
</body>
</html>
