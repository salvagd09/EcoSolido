import { useState, useEffect, useCallback } from 'react';
import './LocationPicker.css';
import LeafletMap from './LeafletMap';
import WarningModal from './WarningModal';
import { reverseGeocode } from '../utils/reverseGeocode';
import { buscarDireccion } from '../utils/buscarDireccion';
import { CENTRO_CARABAYLLO, MENSAJE_FUERA_DE_CARABAYLLO, estaEnCarabayllo } from '../utils/limitesCarabayllo';

export default function LocationPicker({ value, onConfirm, fontScale = 1 }) {
  const [isOpen, setIsOpen] = useState(false);
  const [coords, setCoords] = useState({ lat: '', lng: '' });
  const [address, setAddress] = useState('');
  const [searchError, setSearchError] = useState('');
  const [confirmed, setConfirmed] = useState(false);
  const [showWarning, setShowWarning] = useState(false);
  const [warningMessage, setWarningMessage] = useState('');
  const [isConfirming, setIsConfirming] = useState(false);
  const [isGettingGPS, setIsGettingGPS] = useState(false);
  const [leafletKey, setLeafletKey] = useState(0);
  const [gpsError, setGpsError] = useState(null);
  const [busqueda, setBusqueda] = useState('');
  const [resultados, setResultados] = useState([]);
  const [buscando, setBuscando] = useState(false);
  const [errorBusqueda, setErrorBusqueda] = useState('');
  // Confirm button enabled only when there is a valid location
  const isLocationReady = coords.lat && coords.lng;

  const closeModal = () => {
    setIsOpen(false);
  };

  const confirmLocation = () => {
    if (!coords.lat || !coords.lng) {
      setWarningMessage('No hay una ubicación seleccionada. Seleccione un punto en el mapa o use el GPS.');
      setShowWarning(true);
      return;
    }
    if (!estaEnCarabayllo(coords.lat, coords.lng)) {
      setWarningMessage(MENSAJE_FUERA_DE_CARABAYLLO + ' Mueva el marcador dentro de la zona marcada en el mapa.');
      setShowWarning(true);
      return;
    }
    setIsConfirming(true);
    setConfirmed(true);

    const locationData = {
      lat: parseFloat(coords.lat),
      lng: parseFloat(coords.lng),
      address
    };

    if (onConfirm) onConfirm(locationData);
    setIsOpen(false);
    setIsConfirming(false);
  };

  // Atajos de teclado (activos cuando el modal está abierto)
  useEffect(() => {
    const handleKeyDown = (e) => {
      if (!isOpen) return;

      // Esc para cerrar modal
      if (e.key === 'Escape') {
        e.preventDefault();
        closeModal();
      }
      // Enter para confirmar ubicación (si hay ubicación seleccionada)
      if (e.key === 'Enter' && isLocationReady && !isConfirming) {
        e.preventDefault();
        confirmLocation();
      }
    };

    if (isOpen) {
      window.addEventListener('keydown', handleKeyDown);
    }
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen, isLocationReady, isConfirming, closeModal, confirmLocation]);

  // Open modal function restores previous behavior and forces map remount
  const openModal = (e) => {
    if (e) {
      e.preventDefault();
      e.stopPropagation();
    }
    setIsOpen(true);
    // Reset errors and stale data
    setGpsError(null);
    setSearchError('');
    setBusqueda('');
    setResultados([]);
    setErrorBusqueda('');
    setAddress('');
    setCoords({ lat: '', lng: '' });
    // Reset map key to remount LeafletMap
    setLeafletKey((k) => k + 1);
    // If there is an existing location, prefill
    if (value && value.lat && value.lng) {
      setCoords({ lat: value.lat.toString(), lng: value.lng.toString() });
      setAddress(value.address || '');
    }
  };

  // Initialize with existing value if provided
  useEffect(() => {
    if (value && value.lat && value.lng) {
      setCoords({ lat: value.lat.toString(), lng: value.lng.toString() });
      setAddress(value.address || '');
      setConfirmed(true);
    }
  }, [value]);

  // Get address when coordinates change (after user selects)
  useEffect(() => {
      if (!coords.lat || !coords.lng) return;
      if (address) return;
      reverseGeocode(parseFloat(coords.lat), parseFloat(coords.lng))
          .then((addr) => {
           setAddress(addr || 'Dirección no disponible');
          })
          .catch(() => setAddress('Dirección no disponible'));
      // Reset confirmation when new coords selected
      setConfirmed(false);
    },[coords]);

  // ---- Search result callbacks from LeafletMap ----
  const handleSearchResult = ({ lat, lng, address: foundAddress }) => {
    setCoords({ lat: lat.toFixed(6), lng: lng.toFixed(6) });
    setAddress(foundAddress);
    setGpsError(null);
    setSearchError('');
    setIsGettingGPS(false);
  };

  const handleSearchError = (msg) => {
    setSearchError(msg);
    setAddress('');
    setIsGettingGPS(false);
  };

  const handleGPS = () => {
    if (!navigator.geolocation) {
      setGpsError('Geolocalización no está disponible en este navegador. Por favor, seleccione la ubicación manualmente en el mapa.');
      return;
    }

    // Verificación rápida de si la geolocalización podría funcionar
    if (!navigator.permissions) {
      setGpsError('Su navegador no soporta verificación de permisos. Use el mapa para seleccionar manualmente.');
      return;
    }

    setIsGettingGPS(true);
    setGpsError(null);
    setSearchError('');

    const options = {
      enableHighAccuracy: true,
      timeout: 60000, // Aumentado a 60 segundos para mejor precisión
      maximumAge: 0,
    };

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude, longitude, accuracy } = pos.coords;
        if (!estaEnCarabayllo(latitude, longitude)) {
          setIsGettingGPS(false);
          setGpsError('Su ubicación actual está fuera de Carabayllo. ' + MENSAJE_FUERA_DE_CARABAYLLO + ' Seleccione el punto manualmente en el mapa.');
          return;
        }
        setCoords({ lat: latitude.toFixed(6), lng: longitude.toFixed(6) });
        setIsGettingGPS(false);
        setLeafletKey((k) => k + 1);
        if (accuracy > 100) {
          setGpsError(`Precisión del GPS baja (${Math.round(accuracy)}m). Puede ajustar manualmente el marcador si es necesario.`);
        } else {
          setGpsError(null);
        }
      },
      (err) => {
        console.error('Error de geolocalización:', err.code, err.message);
        let msg = '';
        if (err.code === err.PERMISSION_DENIED) {
          msg = 'Permiso denegado. Use el mapa para seleccionar manualmente (click derecho para colocar el marcador).';
        } else if (err.code === err.POSITION_UNAVAILABLE) {
          msg = 'No se pudo obtener la ubicación. Verifique que el GPS esté activado.';
        } else if (err.code === err.TIMEOUT) {
          msg = 'Se agotó el tiempo de espera (60s). Posibles causas: 1) GPS desactivado, 2) Está en interiores o área con mala señal, 3) Su dispositivo no tiene GPS. Intente de nuevo o use el mapa para seleccionar manualmente.';
        } else {
          msg = `Error: ${err.message}`;
        }
        setGpsError(msg);
        setIsGettingGPS(false);
      },
      options
    );
  };

  const handleBuscar = async () => {
    const texto = busqueda.trim();
    if (texto.length < 3 || buscando) return;
    setBuscando(true);
    setErrorBusqueda('');
    setResultados([]);
    try {
      const encontrados = await buscarDireccion(texto);
      if (encontrados.length === 0) {
        setErrorBusqueda('No se encontró esa dirección en Carabayllo. Pruebe con el nombre de la avenida o calle (por ejemplo, "Av. Túpac Amaru") o marque el punto en el mapa.');
      }
      setResultados(encontrados);
    } catch {
      setErrorBusqueda('No se pudo buscar en este momento. Marque el punto directamente en el mapa.');
    } finally {
      setBuscando(false);
    }
  };

  const elegirResultado = (r) => {
    setCoords({ lat: r.lat.toFixed(6), lng: r.lng.toFixed(6) });
    setAddress(r.direccion);
    setResultados([]);
    setErrorBusqueda('');
    setGpsError(null);
    setLeafletKey((k) => k + 1);
  };

  const handleMapSelect = useCallback((c) => {
    setCoords({
      lat: c.lat.toFixed(6),
      lng: c.lng.toFixed(6)
    });
    setAddress("");
    setGpsError(null);
    setSearchError("");
  }, []);

  // Render compact view when modal is closed
  if (!isOpen) {
    return (
      <div className="location-picker__status"  style={{ '--font-scale': fontScale }} >
        <div className="location-picker__status-header">
          <div className="location-picker__title-group">
            <label className="location-picker__label">UBICACIÓN DEL LOCAL (CARABAYLLO):</label>
            <span className="location-picker__required">*</span>
          </div>
          <button
            type="button"
            className={confirmed ? "location-picker__modify-btn" : "location-picker__open-btn"}
            onClick={openModal}
          >
            {confirmed ? "Modificar ubicación" : "Registrar ubicación"}
          </button>
        </div>
        {confirmed && (
          <>
            <p className="location-picker__success">✅ Ubicación confirmada:</p>
            <div className="location-picker__address-display">{address}</div>
          </>
        )}
      </div>
    );
  }

  // Render modal with simple inputs
  return (
    <div className="location-picker-modal-overlay"  style={{ '--font-scale': fontScale }} onClick={closeModal}>
      <div className="location-picker-modal" onClick={(e) => e.stopPropagation()}>
        <div className="location-picker-modal__header">
          <h3 className="location-picker-modal__title">Registrar ubicación</h3>
          <button type="button" className="location-picker-modal__close" onClick={closeModal} aria-label="Cerrar modal">×</button>
        </div>
        <div className="location-picker-modal__body">
          <button type="button" className="location-picker-modal__gps-btn" onClick={handleGPS} disabled={isGettingGPS}>
            {isGettingGPS ? (
              <span><span className="location-picker-modal__gps-spinner" /> Obteniendo ubicación...</span>
            ) : (
              <span>Usar mi ubicación actual</span>
            )}
          </button>
          {gpsError && (
            <p className="location-picker-modal__gps-warning">
              ⚠️ {gpsError}
            </p>
          )}
          <div className="location-picker-modal__search">
            <label htmlFor="lp-busqueda" className="location-picker-modal__search-label">
              O busque la dirección de su local
            </label>
            <div className="location-picker-modal__search-row">
              <input
                id="lp-busqueda"
                type="search"
                className="location-picker-modal__search-input"
                placeholder="Ej.: Av. Túpac Amaru 4500"
                value={busqueda}
                onChange={(e) => setBusqueda(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    // Evita enviar el formulario de registro y confirmar la ubicación
                    e.preventDefault();
                    e.stopPropagation();
                    handleBuscar();
                  }
                }}
              />
              <button
                type="button"
                className="location-picker-modal__search-btn"
                onClick={handleBuscar}
                disabled={buscando || busqueda.trim().length < 3}
              >
                {buscando ? 'Buscando...' : 'Buscar'}
              </button>
            </div>
            {errorBusqueda && <p className="location-picker-modal__search-error">{errorBusqueda}</p>}
            {resultados.length > 0 && (
              <ul className="location-picker-modal__search-results">
                {resultados.map((r) => (
                  <li key={`${r.lat},${r.lng}`}>
                    <button type="button" onClick={() => elegirResultado(r)}>
                      {r.direccion}
                    </button>
                  </li>
                ))}
              </ul>
            )}
            <p className="location-picker-modal__search-hint">
              Después de elegir, revise que el marcador esté sobre su local y arrástrelo si hace falta.
            </p>
          </div>
          <div className="location-picker-modal__map-container">
            <LeafletMap
              key={leafletKey}
              initialPosition={coords.lat ? { lat: parseFloat(coords.lat), lng: parseFloat(coords.lng) } : CENTRO_CARABAYLLO}
              onSelect={handleMapSelect}
              onSearchResult={handleSearchResult}
              onSearchError={handleSearchError}
              draggable={true}
              onConfirm={confirmLocation}
              onCancel={closeModal}
              onGPS={handleGPS}
              fontScale={fontScale}
            />
          </div>
          <p className="location-picker-modal__map-hint">
            <strong>Arrastrar marcador:</strong> Ajustar ubicación exacta &nbsp;|&nbsp;
            <strong>Click derecho:</strong> Mover marcador al punto &nbsp;|&nbsp;
            <strong>Mapa:</strong> Arrastrar para mover
          </p>

          <div className="location-picker-modal__actions">
            <button
              type="button"
              className="location-picker-modal__btn location-picker-modal__btn--confirm"
              disabled={!isLocationReady || isConfirming}
              onClick={confirmLocation}
            >
              {isConfirming ? 'Confirmando...' : 'Confirmar ubicación'}
            </button>
            <button
              type="button"
              className="location-picker-modal__btn location-picker-modal__btn--cancel"
              onClick={closeModal}
            >
              Cancelar
            </button>
          </div>
        </div>
      </div>

      {showWarning && (
        <WarningModal
          message={warningMessage}
          onClose={() => setShowWarning(false)}
        />
      )}
    </div>
  );
}
