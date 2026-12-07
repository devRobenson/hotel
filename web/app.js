// ===== Gestion d'hôtel - frontend =====
const $ = id => document.getElementById(id);
let chambresCache = [], clientsCache = [], reservationsCache = [];
let chambreSel = null, clientSel = null, reservationSel = null;

function statut(msg) { $('statut').textContent = '  ' + msg; }

async function api(chemin, params) {
  const opt = params ? {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(params).toString()
  } : {};
  const rep = await fetch(chemin, opt);
  const data = await rep.json().catch(() => ({}));
  if (!rep.ok) throw new Error(data.erreur || ('Erreur ' + rep.status));
  return data;
}

// ---------- Onglets ----------
document.querySelectorAll('.onglet').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.onglet').forEach(b => b.classList.remove('actif'));
    document.querySelectorAll('.page').forEach(p => p.classList.remove('actif'));
    btn.classList.add('actif');
    $(btn.dataset.onglet).classList.add('actif');
    if (btn.dataset.onglet === 'reservations') chargerListesReservations();
    if (btn.dataset.onglet === 'synthese') calculerSynthese();
  });
});

// ---------- Chambres ----------
async function chargerChambres() {
  chambresCache = await api('/api/chambres');
  rendreTable('table-chambres',
    ['ID', 'Numéro', 'Tarif', 'Catégorie'],
    chambresCache.map(c => [c.id, c.numero, c.tarif, c.categorie]),
    c => { chambreSel = c; $('ch-id').value = c.id; $('ch-numero').value = c.numero;
           $('ch-tarif').value = c.tarif; $('ch-categorie').value = c.categorie; });
  statut(chambresCache.length + ' chambre(s).');
}
$('form-chambre').addEventListener('submit', async e => {
  e.preventDefault();
  const p = { numero: $('ch-numero').value, tarif: $('ch-tarif').value,
              categorie: $('ch-categorie').value };
  try { await api('/api/chambres', p); statut('Chambre ajoutée.'); chargerChambres(); }
  catch (err) { statut('Erreur : ' + err.message); }
});
$('ch-modifier').addEventListener('click', async () => {
  if (!chambreSel) return statut('Sélectionnez une chambre.');
  try {
    await api('/api/chambres/modifier', { id: chambreSel.id,
      numero: $('ch-numero').value, tarif: $('ch-tarif').value,
      categorie: $('ch-categorie').value });
    statut('Chambre modifiée.'); chargerChambres();
  } catch (err) { statut('Erreur : ' + err.message); }
});
$('ch-supprimer').addEventListener('click', async () => {
  if (!chambreSel) return statut('Sélectionnez une chambre.');
  if (!confirm('Supprimer la chambre ' + chambreSel.numero + ' ?')) return;
  try { await api('/api/chambres/supprimer', { id: chambreSel.id });
        statut('Chambre supprimée.'); chargerChambres(); }
  catch (err) { statut('Erreur : ' + err.message); }
});
$('ch-nouveau').addEventListener('click', () => {
  chambreSel = null; $('form-chambre').reset(); $('ch-id').value = '';
});
$('ch-recherche').addEventListener('input', () => filtrer('table-chambres', $('ch-recherche').value));

// ---------- Clients ----------
async function chargerClients() {
  clientsCache = await api('/api/clients');
  rendreTable('table-clients', ['ID', 'Nom', 'Téléphone'],
    clientsCache.map(c => [c.id, c.nom, c.telephone]),
    c => { clientSel = c; $('cl-id').value = c.id; $('cl-nom').value = c.nom;
           $('cl-tel').value = c.telephone; });
  statut(clientsCache.length + ' client(s).');
}
$('form-client').addEventListener('submit', async e => {
  e.preventDefault();
  try {
    await api('/api/clients', { nom: $('cl-nom').value, telephone: $('cl-tel').value });
    statut('Client ajouté.'); chargerClients();
  } catch (err) { statut('Erreur : ' + err.message); }
});
$('cl-modifier').addEventListener('click', async () => {
  if (!clientSel) return statut('Sélectionnez un client.');
  try {
    await api('/api/clients/modifier', { id: clientSel.id,
      nom: $('cl-nom').value, telephone: $('cl-tel').value });
    statut('Client modifié.'); chargerClients();
  } catch (err) { statut('Erreur : ' + err.message); }
});
$('cl-supprimer').addEventListener('click', async () => {
  if (!clientSel) return statut('Sélectionnez un client.');
  if (!confirm('Supprimer le client ' + clientSel.nom + ' ?')) return;
  try { await api('/api/clients/supprimer', { id: clientSel.id });
        statut('Client supprimé.'); chargerClients(); }
  catch (err) { statut('Erreur : ' + err.message); }
});
$('cl-nouveau').addEventListener('click', () => {
  clientSel = null; $('form-client').reset(); $('cl-id').value = '';
});
$('cl-recherche').addEventListener('input', () => filtrer('table-clients', $('cl-recherche').value));

// ---------- Réservations ----------
async function chargerListesReservations() {
  chambresCache = await api('/api/chambres');
  clientsCache = await api('/api/clients');
  $('r-chambre').innerHTML = chambresCache.map(c =>
    `<option value="${c.id}">${c.label}</option>`).join('');
  $('r-client').innerHTML = clientsCache.map(c =>
    `<option value="${c.id}">${c.label}</option>`).join('');
  await chargerReservations();
}
async function chargerReservations() {
  reservationsCache = await api('/api/reservations');
  rendreTable('table-reservations',
    ['ID', 'Chambre', 'Client', 'Arrivée', 'Départ', 'Nuits', 'Tarif/nuit', 'Montant', 'Statut'],
    reservationsCache.map(r => [r.id, r.chambre, r.client, r.arrivee, r.depart,
      r.nuits, r.tarif_nuit, r.montant, r.statut]),
    r => { reservationSel = r; });
  statut(reservationsCache.length + ' réservation(s).');
}
$('form-reservation').addEventListener('submit', async e => {
  e.preventDefault();
  try {
    const rep = await api('/api/reservations', {
      chambre_id: $('r-chambre').value, client_id: $('r-client').value,
      arrivee: $('r-arrivee').value, depart: $('r-depart').value });
    statut('Réservation confirmée — montant : ' + rep.montant + ' FCFA.');
    chargerReservations();
  } catch (err) { statut('Refusé : ' + err.message); }
});
$('r-annuler').addEventListener('click', async () => {
  if (!reservationSel) return statut('Sélectionnez une réservation.');
  try { await api('/api/reservations/annuler', { id: reservationSel.id });
        statut('Réservation annulée.'); chargerReservations(); }
  catch (err) { statut('Erreur : ' + err.message); }
});
$('r-supprimer').addEventListener('click', async () => {
  if (!reservationSel) return statut('Sélectionnez une réservation.');
  if (!confirm('Supprimer la réservation n°' + reservationSel.id + ' ? (uniquement si annulée)')) return;
  try { await api('/api/reservations/supprimer', { id: reservationSel.id });
        statut('Réservation supprimée.'); chargerReservations(); }
  catch (err) { statut('Erreur : ' + err.message); }
});
$('r-refresh').addEventListener('click', chargerReservations);
$('r-recherche').addEventListener('input', () => filtrer('table-reservations', $('r-recherche').value));

// ---------- Synthèse ----------
async function calculerSynthese() {
  const date = $('s-date').value || new Date().toISOString().slice(0, 10);
  try {
    const s = await api('/api/synthese?date=' + date);
    $('s-resultats').innerHTML = s.totalChambres === 0
      ? '<b>Aucune chambre enregistrée.</b>'
      : `<b>Taux d'occupation au ${s.date} : ${s.taux.toFixed(1)}%</b><br>` +
        `Réservations actives : ${s.nbReservations}` +
        (s.nbReservations === 0 ? ' (aucune donnée)' : '');
    rendreTable('table-synthese',
      ['Chambre', 'Client', 'Arrivée', 'Départ', 'Tarif/nuit', 'Montant'],
      s.reservations.map(r => [r.chambre, r.client, r.arrivee, r.depart,
        r.tarif_nuit, r.montant]));
    if (s.nbReservations === 0) statut('Aucune réservation active à cette date.');
  } catch (err) { statut('Erreur : ' + err.message); }
}
$('s-calculer').addEventListener('click', calculerSynthese);
$('s-montant').addEventListener('click', () => {
  const nuits = parseInt($('s-nuits').value), tarif = parseFloat($('s-tarif').value);
  if (!nuits || nuits <= 0 || !tarif || tarif <= 0) {
    $('s-montant-resultat').textContent = 'Valeurs invalides.'; return;
  }
  $('s-montant-resultat').innerHTML =
    `<b>${nuits} nuit(s) × ${tarif} FCFA = ${(nuits * tarif).toLocaleString('fr-FR')} FCFA</b>`;
});

// ---------- Utilitaires ----------
function rendreTable(id, colonnes, lignes, onSelect) {
  const table = $(id);
  table.innerHTML = '<thead><tr>' + colonnes.map(c => `<th>${c}</th>`).join('') +
    '</tr></thead><tbody>' + lignes.map(l =>
      `<tr data-idx="${lignes.indexOf(l)}" class="${id === 'table-chambres' && chambreSel && l[0] === chambreSel.id || id === 'table-clients' && clientSel && l[0] === clientSel.id || id === 'table-reservations' && reservationSel && l[0] === reservationSel.id ? 'sel' : ''}">` +
      l.map(v => `<td>${v}</td>`).join('') + '</tr>').join('') + '</tbody>';
  if (onSelect) {
    table.querySelectorAll('tbody tr').forEach((tr, i) =>
      tr.addEventListener('click', () => onSelect(
        id === 'table-chambres' ? chambresCache[i]
        : id === 'table-clients' ? clientsCache[i]
        : reservationsCache[i])));
  }
}
let donneesFiltrees = {};
function filtrer(id, texte) {
  texte = texte.toLowerCase();
  $(id).querySelectorAll('tbody tr').forEach(tr => {
    tr.style.display = tr.textContent.toLowerCase().includes(texte) ? '' : 'none';
  });
}

// ---------- Init ----------
$('s-date').value = new Date().toISOString().slice(0, 10);
$('r-arrivee').value = new Date().toISOString().slice(0, 10);
$('r-depart').value = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
chargerChambres(); chargerClients(); chargerReservations();
